package com.phsa.phsalrasmartfhirpatientsummaryapi.services.fhir.bundleServices.fhirBundleProcessor;

import com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors.AbstractBundleProcessor;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import org.hl7.fhir.r4.model.AllergyIntolerance;
import org.hl7.fhir.r4.model.Bundle;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class FhirAllergyIntoleranceBundleProcessor extends AbstractBundleProcessor implements FhirBundleProcessors {

    public FhirAllergyIntoleranceBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(String patientId) {
        // Retrieve all AllergyIntolerance resources for the given patient
        List<AllergyIntolerance> allergyIntolerances = emrResourcesRequestService.getAllergyIntolerancesForPatient(patientId, null);

        if (allergyIntolerances.isEmpty()) {
            return List.of();
        }

        // Convert each AllergyIntolerance resource to a BundleEntryComponent
        return allergyIntolerances.stream()
                .map(this::createAllergyIntoleranceBundleEntry)
                .collect(Collectors.toList());
    }

    private Bundle.BundleEntryComponent createAllergyIntoleranceBundleEntry(AllergyIntolerance allergyIntolerance) {
        return new Bundle.BundleEntryComponent()
                .setResource(allergyIntolerance)
                .setFullUrl("urn:uuid:" + allergyIntolerance.getId());
    }
}
