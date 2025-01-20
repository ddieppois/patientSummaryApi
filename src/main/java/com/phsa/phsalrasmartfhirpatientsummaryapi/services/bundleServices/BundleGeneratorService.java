package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.validation.FhirValidator;
import ca.uhn.fhir.validation.ValidationOptions;
import ca.uhn.fhir.validation.ValidationResult;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.AdditionalNoteBundleSection;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.BundleTypeEnum;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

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
    private final ImmunizationLocalBundleProcessor immunizationBundleProcessor;
    private final BinaryBundleProcessor binaryBundleProcessor;

    public String generateFhirBundle(PatientSummaryResponse response, BundleTypeEnum type) {
        // Generate the FHIR Bundle
        Bundle bundle = createFhirBundle(response, type);

        // Placeholder for bundle validation
        validateBundle(bundle);

        switch (type) {
            case COMMUNICATION_REQUEST:
                // Create a CommunicationRequest resource and embed both the Bundle and Binary
                Binary binary = binaryBundleProcessor.processBundleResource(response);
                Communication communication = createCommunicationWithEmbeddedResources(bundle, binary);
                return fhirContext.newJsonParser().setPrettyPrint(true).encodeResourceToString(communication);
            case TRANSACTION_BUNDLE:
//                return generateTransactionBundle(bundle, binary);
                return fhirContext.newJsonParser().setPrettyPrint(true).encodeResourceToString(bundle);
            default:
                return fhirContext.newJsonParser().setPrettyPrint(true).encodeResourceToString(bundle);
        }
    }

    private Communication createCommunicationWithEmbeddedResources(Bundle bundle, Binary binary) {
        Communication communication = new Communication();

        communication.setId("urn:uuid:" + UUID.randomUUID());

        communication.setStatus(Communication.CommunicationStatus.NOTDONE);
        communication.setPriority(Communication.CommunicationPriority.ROUTINE);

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

    private Bundle createFhirBundle(PatientSummaryResponse response, BundleTypeEnum type) {
        // Create the Bundle resource
        Bundle bundle = new Bundle();
        bundle.setId(BUNDLE_TITLE + "-" + response.getPatientId());
        bundle.setType(
                type == BundleTypeEnum.TRANSACTION_BUNDLE
                        ? Bundle.BundleType.TRANSACTION
                        : Bundle.BundleType.DOCUMENT
        );
        bundle.setTimestamp(new Date());
        bundle.getMeta().addProfile(BUNDLE_PROFILE);

        // Set the identifier
        Identifier identifier = new Identifier();
        identifier.setSystem(BUNDLE_IDENTIFIER_SYSTEM);
        identifier.setValue(BUNDLE_IDENTIFIER_VALUE);
        bundle.setIdentifier(identifier);

        // Collect entries from all processors
        List<Bundle.BundleEntryComponent> bundleEntries = new ArrayList<>();
        bundleEntries.addAll(patientBundleProcessor.processBundleResource(response));
        bundleEntries.addAll(practitionerBundleProcessor.processBundleResource(response));
        bundleEntries.addAll(organizationBundleProcessor.processBundleResource(response));
        bundleEntries.addAll(observationBundleProcessor.processBundleResource(response));
        bundleEntries.addAll(conditionsBundleProcessor.processBundleResource(response));
        bundleEntries.addAll(proceduresBundleProcessor.processBundleResource(response));
        bundleEntries.addAll(medicationStatementBundleProcessor.processBundleResource(response));
        bundleEntries.addAll(allergyIntoleranceBundleProcessor.processBundleResource(response));
        bundleEntries.addAll(immunizationBundleProcessor.processBundleResource(response));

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
