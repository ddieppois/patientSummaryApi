package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.validation.FhirValidator;
import ca.uhn.fhir.validation.ValidationOptions;
import ca.uhn.fhir.validation.ValidationResult;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.AdditionalNoteBundleSection;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.FhirRecipient;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.generators.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.*;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.BUNDLE_IDENTIFIER_SYSTEM;
import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.BUNDLE_PROFILE;

@Service
@RequiredArgsConstructor
@Slf4j
public class BundleGeneratorService {

    @Value("${phsa.fhir.endpoint.communicationRequest}")
    private String communicationRequestEndpoint;

    private final FhirContext fhirContext;
    private final AllergyIntoleranceBundleGenerator allergyIntoleranceBundleProcessor;
    private final CompositionBundleGenerator compositionBundleGenerator;
    private final ConditionsBundleGenerator conditionsBundleProcessor;
    private final MedicationStatementBundleGenerator medicationStatementBundleProcessor;
    private final PatientBundleGenerator patientBundleProcessor;
    private final PractitionerBundleGenerator practitionerBundleProcessor;
    private final ObservationBundleGenerator observationBundleProcessor;
    private final OrganizationBundleGenerator organizationBundleProcessor;
    private final ProceduresBundleGenerator proceduresBundleProcessor;
    private final ImmunizationLocalBundleGenerator immunizationBundleProcessor;
    private final BinaryBundleGenerator binaryBundleProcessor;

    public String generateFhirBundle(PatientSummaryResponse response) {
        // Generate the FHIR Bundle
        Bundle bundle = createFhirBundle(response);

        validateBundle(bundle);

        //Return Bundle as Json object
        return fhirContext.newJsonParser().setPrettyPrint(true).encodeResourceToString(bundle);
    }

    public String processCommunication(PatientSummaryResponse response, String token) {
        // Generate the FHIR Bundle
        Bundle bundle = createFhirBundle(response);
        validateBundle(bundle);

        // Create a CommunicationRequest resource and embed both the Bundle and Binary
        Binary binary = binaryBundleProcessor.processBundleResource(response);
        Communication communication = createCommunicationWithEmbeddedResources(bundle, binary, response);
        String communicationJson = fhirContext.newJsonParser()
                .setPrettyPrint(true)
                .encodeResourceToString(communication);
        log.info("Full Communication object: {}", communicationJson);
        postCommunicationRequest(fhirContext.newJsonParser().setPrettyPrint(true).encodeResourceToString(communication), token);
        return fhirContext.newJsonParser().setPrettyPrint(true).encodeResourceToString(bundle);
    }

    public void postCommunicationRequest(String communicationRequest, String token) {
        RestTemplate restTemplate = new RestTemplate();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        String cleanedToken = token.startsWith("Bearer ") ? token.substring(7) : token;

        headers.setBearerAuth(cleanedToken);

        HttpEntity<String> requestEntity = new HttpEntity<>(communicationRequest, headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    communicationRequestEndpoint,
                    HttpMethod.POST,
                    requestEntity,
                    String.class
            );

            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("Successfully posted Communication request. Response: {}", response.getBody());
            } else {
                log.error("Failed to post Communication request. Status: {}, Response: {}",
                        response.getStatusCode(), response.getBody());
            }
        } catch (HttpClientErrorException e) {
            log.error("HTTP error while posting Communication request: {}", e.getResponseBodyAsString(), e);
        } catch (RestClientException e) {
            log.error("Error while posting Communication request: {}", e.getMessage(), e);
        }
    }

    private Communication createCommunicationWithEmbeddedResources(Bundle bundle, Binary binary, PatientSummaryResponse response) {
        FhirRecipient fhirRecipient = FhirRecipient.fromName(response.getFhirRecipient());

        if (fhirRecipient == null) {
            throw new NoSuchElementException("FhirRecipient value not found.");
        }

        Communication communication = new Communication();

        communication.setId("urn:uuid:" + UUID.randomUUID());

        communication.setStatus(Communication.CommunicationStatus.NOTDONE);
        communication.setPriority(Communication.CommunicationPriority.ROUTINE);

        communication.setSubject(new Reference("Patient/" + bundle.getIdentifier().getValue()));

        // Create and embed sender and recipient Practitioners
        Practitioner senderPractitioner = createPractitioner("sender", "https://fhir.infoway-inforoute.ca/NamingSystem/ca-bc-license-physician", response.getPractitionerId());
        Practitioner recipientPractitioner = createPractitionerFromFhirRecipient("recipient", fhirRecipient);

        communication.addContained(bundle);
        communication.addContained(binary);
        communication.addContained(senderPractitioner);
        communication.addContained(recipientPractitioner);

        // Add payloads to reference the contained resources
        Communication.CommunicationPayloadComponent bundlePayload = new Communication.CommunicationPayloadComponent();
        bundlePayload.setContent(new Reference("#" + bundle.getId()));
        communication.addPayload(bundlePayload);

        Communication.CommunicationPayloadComponent binaryPayload = new Communication.CommunicationPayloadComponent();
        binaryPayload.setContent(new Reference("#" + binary.getId()));
        communication.addPayload(binaryPayload);

        // Add sender and recipient references
        communication.setSender(new Reference("#sender"));
        communication.addRecipient(new Reference("#recipient"));

        return communication;
    }

    private Practitioner createPractitionerFromFhirRecipient(String id, FhirRecipient fhirRecipient) {
        Practitioner practitioner = new Practitioner();
        practitioner.setId(id);

        Identifier identifier = new Identifier();
        identifier.setSystem(fhirRecipient.getSystem());
        identifier.setValue(fhirRecipient.getValue());

        practitioner.addIdentifier(identifier);
        return practitioner;
    }

    private Practitioner createPractitioner(String id, String system, String value) {
        Practitioner practitioner = new Practitioner();
        practitioner.setId(id);

        Identifier identifier = new Identifier();
        identifier.setSystem(system);
        identifier.setValue(value);

        practitioner.addIdentifier(identifier);
        return practitioner;
    }

    private Bundle createFhirBundle(PatientSummaryResponse response) {
        // Create the Bundle resource
        Bundle bundle = new Bundle();
        bundle.setId(String.valueOf(UUID.randomUUID()));
        bundle.setType(Bundle.BundleType.DOCUMENT);
        bundle.setTimestamp(new Date());
        bundle.getMeta().addProfile(BUNDLE_PROFILE);

        // Set the identifier
        Identifier identifier = new Identifier();
        identifier.setSystem(BUNDLE_IDENTIFIER_SYSTEM);
        identifier.setValue(bundle.getId());
        bundle.setIdentifier(identifier);

        // Collect entries from all processors
        List<Bundle.BundleEntryComponent> bundleEntries = new ArrayList<>();
        bundleEntries.addAll(patientBundleProcessor.processBundleResource(response));
        bundleEntries.addAll(practitionerBundleProcessor.processBundleResource(response));
//        bundleEntries.addAll(organizationBundleProcessor.processBundleResource(response));
        bundleEntries.addAll(observationBundleProcessor.processBundleResource(response));
        bundleEntries.addAll(conditionsBundleProcessor.processBundleResource(response));
        bundleEntries.addAll(proceduresBundleProcessor.processBundleResource(response));
        bundleEntries.addAll(medicationStatementBundleProcessor.processBundleResource(response));
        bundleEntries.addAll(allergyIntoleranceBundleProcessor.processBundleResource(response));
        bundleEntries.addAll(immunizationBundleProcessor.processBundleResource(response));

        AdditionalNoteBundleSection additionalNoteBundleSection = new AdditionalNoteBundleSection(response.getFamilyHistoryData(), response.getAdvancedDirectivesData());
        bundleEntries.addAll(0, compositionBundleGenerator.processBundleResource(bundleEntries, additionalNoteBundleSection, bundle.getId()));

        // Set the updated entries in the bundle
        bundle.setEntry(bundleEntries);

        return bundle;
    }

    public void validateBundle(Bundle bundle) {
        log.info("Validating FHIR Bundle...");

        // Create a FHIR Validator
        FhirValidator validator = fhirContext.newValidator();

        // Add validation options for specific profile
        ValidationOptions options = new ValidationOptions()
                .addProfile("http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/bundle-ca-ps|2.0.0-DFT-Ballot");

        ValidationResult result = validator.validateWithResult(bundle, options);

        if (result.isSuccessful()) {
            log.info("FHIR Bundle validation passed successfully.");
        } else {
            log.error("FHIR Bundle validation failed:");
            result.getMessages().forEach(message ->
                    log.error(" - {}: {}", message.getSeverity(), message.getMessage()));
        }
    }
}
