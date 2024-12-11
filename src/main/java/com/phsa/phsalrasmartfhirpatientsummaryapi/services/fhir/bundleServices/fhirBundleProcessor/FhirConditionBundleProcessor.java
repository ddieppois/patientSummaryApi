package com.phsa.phsalrasmartfhirpatientsummaryapi.services.fhir.bundleServices.fhirBundleProcessor;

import com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors.AbstractBundleProcessor;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Condition;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class FhirConditionBundleProcessor extends AbstractBundleProcessor implements FhirBundleProcessors {

    // Constructor matches superclass requirement
    public FhirConditionBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(String patientId) {
        // Retrieve all Condition resources for the given patient
        List<Condition> conditions = emrResourcesRequestService.getConditionsForPatient(patientId, null);

        if (conditions.isEmpty()) {
            return List.of();
        }

        // Convert each Condition resource to a BundleEntryComponent
        return conditions.stream()
                .map(this::createConditionBundleEntry)
                .collect(Collectors.toList());
    }

    private Bundle.BundleEntryComponent createConditionBundleEntry(Condition condition) {
        return new Bundle.BundleEntryComponent()
                .setResource(condition)
                .setFullUrl("urn:uuid:" + condition.getId());
    }
}
