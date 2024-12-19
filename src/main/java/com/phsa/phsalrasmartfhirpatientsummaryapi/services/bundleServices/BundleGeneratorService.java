package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices;

import ca.uhn.fhir.context.FhirContext;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Identifier;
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
        // Step 1: Generate the FHIR Bundle
        Bundle bundle = createFhirBundle(response, authorizationHeader, phsaAuthorizationHeader);

        // Step 2: Placeholder for bundle validation (currently logging only)
        validateBundle(bundle);

        // Step 3: Convert the Bundle to JSON
        return fhirContext.newJsonParser().setPrettyPrint(true).encodeResourceToString(bundle);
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
        bundleEntries.addAll(binaryBundleProcessor.processBundleResource(response, null));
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
