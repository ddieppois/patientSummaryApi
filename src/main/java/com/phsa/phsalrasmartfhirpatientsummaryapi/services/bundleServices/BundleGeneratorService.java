package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices;

import ca.uhn.fhir.context.FhirContext;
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
    private final ImmunizationBundleProcessor immunizationBundleProcessor;
    private final BinaryBundleProcessor binaryBundleProcessor;

    public String generateFhirBundle(PatientSummaryResponse response, String authorizationHeader, String phsaAuthorizationHeader) {
        // Generate the FHIR Bundle
        Bundle bundle = createFhirBundle(response, authorizationHeader, phsaAuthorizationHeader);

        // Generate the Binary resource
        Binary binary = binaryBundleProcessor.processBundleResource(response, null);

        // Placeholder for bundle validation
        validateBundle(bundle);

        // Create a CommunicationRequest resource and embed both the Bundle and Binary
        CommunicationRequest communicationRequest = createCommunicationRequestWithEmbeddedResources(bundle, binary);

        // Convert the CommunicationRequest to JSON
        return fhirContext.newJsonParser().setPrettyPrint(true).encodeResourceToString(communicationRequest);
    }

    private CommunicationRequest createCommunicationRequestWithEmbeddedResources(Bundle bundle, Binary binary) {
        CommunicationRequest communicationRequest = new CommunicationRequest();

        // Set a unique ID for the CommunicationRequest
        communicationRequest.setId("CommReq-" + bundle.getId());

        // Set the status and priority
        communicationRequest.setStatus(CommunicationRequest.CommunicationRequestStatus.ACTIVE);
        communicationRequest.setPriority(CommunicationRequest.CommunicationPriority.ROUTINE);

        // Add the subject (e.g., patient or group)
        communicationRequest.setSubject(new Reference("Patient/" + bundle.getIdentifier().getValue()));

        // Add the date of authorship
        communicationRequest.setAuthoredOn(new Date());

        // Embed the Bundle and Binary as contained resources
        communicationRequest.addContained(bundle);
        communicationRequest.addContained(binary);

        // Add payloads to reference the contained resources
        CommunicationRequest.CommunicationRequestPayloadComponent bundlePayload = new CommunicationRequest.CommunicationRequestPayloadComponent();
        bundlePayload.setContent(new Reference("#" + bundle.getId()));
        communicationRequest.addPayload(bundlePayload);

        CommunicationRequest.CommunicationRequestPayloadComponent binaryPayload = new CommunicationRequest.CommunicationRequestPayloadComponent();
        binaryPayload.setContent(new Reference("#" + binary.getId()));
        communicationRequest.addPayload(binaryPayload);

        return communicationRequest;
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

        bundleEntries.addAll(0, compositionBundleProcessor.processBundleResource(bundleEntries, bundle.getId()));

        // Set the updated entries in the bundle
        bundle.setEntry(bundleEntries);

        return bundle;
    }

    private void validateBundle(Bundle bundle) {
        log.info("Validating FHIR Bundle...");
        // Placeholder: Add validation logic here if required in the future
        // Currently, this method just logs the validation step
        log.info("FHIR Bundle validation is currently a placeholder.");
    }
}
