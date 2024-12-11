package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.validation.FhirValidator;
import ca.uhn.fhir.validation.ValidationOptions;
import ca.uhn.fhir.validation.ValidationResult;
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
    private final ProceduresBundleProcessor proceduresBundleProcessor;
    private final ImmunizationBundleProcessor immunizationBundleProcessor;
    private final BinaryBundleProcessor binaryBundleProcessor;

    public String generateFhirBundle(PatientSummaryResponse response, String authorizationHeader, String phsaAuthorizationHeader) {
        Bundle bundle = createFhirBundle(response, authorizationHeader, phsaAuthorizationHeader);

        ValidationResult validationResult = validateBundle(bundle);

        if (!validationResult.isSuccessful()) {
            log.info("Bundle is invalid:");
            validationResult.getMessages().forEach(message ->
                    log.info(" - " + message.getSeverity() + ": " + message.getLocationString() + " - " + message.getMessage()));
        } else {
            log.info("Bundle is valid.");
        }

        return fhirContext.newJsonParser().setPrettyPrint(true).encodeResourceToString(bundle);
    }

    private Bundle createFhirBundle(PatientSummaryResponse response, String authorizationHeader,
                                    String phsaAuthorizationHeader) {
        Bundle bundle = new Bundle();
        bundle.setId("PatientSummary-" + response.getPatientId() + "-" + BUNDLE_TITLE);
        bundle.setType(Bundle.BundleType.DOCUMENT);
        bundle.setTimestamp(new Date());
        bundle.getMeta().addProfile(BUNDLE_PROFILE);

        Identifier identifier = new Identifier();
        identifier.setSystem(BUNDLE_IDENTIFIER_SYSTEM);
        identifier.setValue(BUNDLE_IDENTIFIER_VALUE);
        bundle.setIdentifier(identifier);

        List<Bundle.BundleEntryComponent> bundleEntries = new ArrayList<>();

        // Add entries from various processors
        bundleEntries.addAll(binaryBundleProcessor.processBundleResource(response, null));
        bundleEntries.addAll(patientBundleProcessor.processBundleResource(response, authorizationHeader));
        bundleEntries.addAll(practitionerBundleProcessor.processBundleResource(response, authorizationHeader));
        bundleEntries.addAll(conditionsBundleProcessor.processBundleResource(response, authorizationHeader));
        bundleEntries.addAll(proceduresBundleProcessor.processBundleResource(response, authorizationHeader));
        bundleEntries.addAll(medicationStatementBundleProcessor.processBundleResource(response, authorizationHeader));
        bundleEntries.addAll(allergyIntoleranceBundleProcessor.processBundleResource(response, authorizationHeader));
        bundleEntries.addAll(immunizationBundleProcessor.processBundleResource(response, phsaAuthorizationHeader));

        // Add the Composition as the first entry in the list
        bundleEntries = compositionBundleProcessor.processBundleResource(bundleEntries, bundle.getId());

        // Set all entries in the bundle
        bundle.setEntry(bundleEntries);

        return bundle;
    }

    private ValidationResult validateBundle(Bundle bundle) {
        FhirValidator validator = fhirContext.newValidator();
        validator.setValidateAgainstStandardSchema(false);
        validator.setValidateAgainstStandardSchematron(false);

        ValidationOptions options = new ValidationOptions()
                .addProfile("http://hl7.org/fhir/StructureDefinition/Bundle");

        return validator.validateWithResult(bundle, options);
    }
}
