package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.validation.FhirValidator;
import ca.uhn.fhir.validation.ValidationOptions;
import ca.uhn.fhir.validation.ValidationResult;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.AdditionalNoteBundleSection;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class BundleGeneratorService {

    private final FhirContext fhirContext;
    private final AllergyIntoleranceBundleProcessor allergyIntoleranceBundleProcessor;
    private final CompositionBundleProcessor compositionBundleProcessor;
    private final ConditionsBundleProcessor conditionsBundleProcessor;
    private final MedicationStatementBundleProcessor medicationStatementBundleProcessor;
    private final PatientBundleProcessor patientBundleProcessor;
    private final PractitionerBundleProcessor practitionerBundleProcessor;
    private final ObservationBundleProcessor observationBundleProcessor;
    private final OrganizationBundleProcessor organizationBundleProcessor;
    private final ProceduresBundleProcessor proceduresBundleProcessor;
    //    private final ImmunizationBundleProcessor immunizationBundleProcessor;
    private final ImmunizationLocalBundleProcessor immunizationBundleProcessor;
    private final BinaryBundleProcessor binaryBundleProcessor;

    public String generateFhirBundle(PatientSummaryResponse response, String authorizationHeader, String phsaAuthorizationHeader) {
        // Generate the FHIR Bundle
        Bundle bundle = createFhirBundle(response, authorizationHeader, phsaAuthorizationHeader);

        // Generate the Binary resource
        Binary binary = binaryBundleProcessor.processBundleResource(response, null);

        // Placeholder for bundle validation
        validateBundle(bundle);

        // Create a CommunicationRequest resource and embed both the Bundle and Binary
        Communication communication = createCommunicationWithEmbeddedResources(bundle, binary);

        // Convert the CommunicationRequest to JSON
        return fhirContext.newJsonParser().setPrettyPrint(true).encodeResourceToString(communication);
    }

    private Communication createCommunicationWithEmbeddedResources(Bundle bundle, Binary binary) {
        Communication communication = new Communication();

        // Set a unique ID for the CommunicationRequest
        communication.setId("CommReq-" + bundle.getId());

        // Set the status and priority
        communication.setStatus(Communication.CommunicationStatus.NOTDONE);
        communication.setPriority(Communication.CommunicationPriority.ROUTINE);

        // Add the subject (e.g., patient or group)
        communication.setSubject(new Reference("Patient/" + bundle.getIdentifier().getValue()));

        // Create and embed sender and recipient Practitioners
        Practitioner senderPractitioner = createPractitioner("sender", "001111");
        Practitioner recipientPractitioner = createPractitioner("recipient", "002222");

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

    private Practitioner createPractitioner(String id, String licenseNumber) {
        Practitioner practitioner = new Practitioner();
        practitioner.setId(id);

        Identifier identifier = new Identifier();
        identifier.setSystem("https://fhir.infoway-inforoute.ca/NamingSystem/ca-bc-license-physician");
        identifier.setValue(licenseNumber);

        practitioner.addIdentifier(identifier);
        return practitioner;
    }

    private Bundle createFhirBundle(PatientSummaryResponse response, String authorizationHeader, String phsaAuthorizationHeader) {
        // Create the Bundle resource
        Bundle bundle = new Bundle();
        bundle.setId("PatientSummary-" + response.getPatientId() + "-" + BUNDLE_TITLE);
        bundle.setType(Bundle.BundleType.DOCUMENT);
        bundle.setTimestamp(new Date());
        bundle.getMeta().addProfile(BUNDLE_PROFILE);

        // Set the identifier
        Identifier identifier = new Identifier();
        identifier.setSystem(BUNDLE_IDENTIFIER_SYSTEM);
        identifier.setValue(BUNDLE_IDENTIFIER_VALUE);
        bundle.setIdentifier(identifier);

        // Collect entries from all processors
        List<Bundle.BundleEntryComponent> bundleEntries = new ArrayList<>();
        bundleEntries.addAll(patientBundleProcessor.processBundleResource(response, authorizationHeader));
        bundleEntries.addAll(practitionerBundleProcessor.processBundleResource(response, authorizationHeader));
        bundleEntries.addAll(organizationBundleProcessor.processBundleResource(response, authorizationHeader));
        bundleEntries.addAll(observationBundleProcessor.processBundleResource(response, authorizationHeader));
        bundleEntries.addAll(conditionsBundleProcessor.processBundleResource(response, authorizationHeader));
        bundleEntries.addAll(proceduresBundleProcessor.processBundleResource(response, authorizationHeader));
        bundleEntries.addAll(medicationStatementBundleProcessor.processBundleResource(response, authorizationHeader));
        bundleEntries.addAll(allergyIntoleranceBundleProcessor.processBundleResource(response, authorizationHeader));
        bundleEntries.addAll(immunizationBundleProcessor.processBundleResource(response, phsaAuthorizationHeader));

        AdditionalNoteBundleSection additionalNoteBundleSection = new AdditionalNoteBundleSection(response.getFamilyHistoryData(), response.getAdvancedDirectivesData());
        bundleEntries.addAll(0, compositionBundleProcessor.processBundleResource(bundleEntries, additionalNoteBundleSection, bundle.getId()));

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
