package com.phsa.phsalrasmartfhirpatientsummaryapi.services.fhir.bundleServices;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.validation.FhirValidator;
import ca.uhn.fhir.validation.ValidationOptions;
import ca.uhn.fhir.validation.ValidationResult;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.fhir.bundleServices.fhirBundleProcessor.*;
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
public class FHIRBundleGeneratorService {

    private final FhirContext fhirContext;
    private final FhirPatientBundleProcessor fhirPatientBundleProcessor;
    private final FhirPractitionerBundleProcessor fhirPractitionerBundleProcessor;
    private final FhirConditionBundleProcessor fhirConditionBundleProcessor;
    private final FhirProcedureBundleProcessor fhirProcedureBundleProcessor;
    private final FhirMedicationBundleProcessor fhirMedicationBundleProcessor;
    private final FhirAllergyIntoleranceBundleProcessor fhirAllergyIntoleranceBundleProcessor;
    private final FhirImmunizationBundleProcessor fhirImmunizationBundleProcessor;
    private final FhirCompositionBundleProcessor fhirCompositionBundleProcessor;

    public String generateFhirBundle(String patientId) {
        Bundle bundle = createFhirBundle(patientId);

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

    private Bundle createFhirBundle(String patientId) {
        Bundle bundle = new Bundle();
        bundle.setId("PatientSummary-" + patientId + "-" + BUNDLE_TITLE);
        bundle.setType(Bundle.BundleType.DOCUMENT);
        bundle.setTimestamp(new Date());
        bundle.getMeta().addProfile(BUNDLE_PROFILE);

        Identifier identifier = new Identifier();
        identifier.setSystem(BUNDLE_IDENTIFIER_SYSTEM);
        identifier.setValue(BUNDLE_IDENTIFIER_VALUE);
        bundle.setIdentifier(identifier);

        List<Bundle.BundleEntryComponent> bundleEntries = new ArrayList<>();

        // Add Patient resource and retrieve practitionerId
        bundleEntries.addAll(fhirPatientBundleProcessor.processBundleResource(patientId));
        String practitionerId = fhirPatientBundleProcessor.getPractitionerId();

        // Add Practitioner resource if practitionerId is available
        if (practitionerId != null) {
            bundleEntries.addAll(fhirPractitionerBundleProcessor.processBundleResource(practitionerId));
        }

        // Add Practitioner resource
        bundleEntries.addAll(fhirPractitionerBundleProcessor.processBundleResource(practitionerId));

        // Add Condition resources
        bundleEntries.addAll(fhirConditionBundleProcessor.processBundleResource(patientId));

        // Add Procedure resources
        bundleEntries.addAll(fhirProcedureBundleProcessor.processBundleResource(patientId));

        // Add MedicationStatement resources
        bundleEntries.addAll(fhirMedicationBundleProcessor.processBundleResource(patientId));

        // Add AllergyIntolerance resources
        bundleEntries.addAll(fhirAllergyIntoleranceBundleProcessor.processBundleResource(patientId));

        // Add Immunization resources
        bundleEntries.addAll(fhirImmunizationBundleProcessor.processBundleResource(patientId));

        // Add Composition resource at the beginning
        List<Bundle.BundleEntryComponent> compositionEntry = fhirCompositionBundleProcessor.processComposition(bundleEntries, patientId);
        bundleEntries.addAll(0, compositionEntry);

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
