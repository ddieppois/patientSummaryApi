package com.phsa.phsalrasmartfhirpatientsummaryapi.services.fhir.bundleServices.fhirBundleProcessor;

import com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors.AbstractBundleProcessor;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Immunization;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class FhirImmunizationBundleProcessor extends AbstractBundleProcessor implements FhirBundleProcessors {

    public FhirImmunizationBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(String patientId) {
        // Retrieve all Immunization resources for the given patient
        List<Immunization> immunizations = emrResourcesRequestService.getImmunizationsForPatient(patientId, null);

        if (immunizations.isEmpty()) {
            return List.of();
        }

        // Convert each Immunization resource to a BundleEntryComponent
        return immunizations.stream()
                .map(this::createImmunizationBundleEntry)
                .collect(Collectors.toList());
    }

    private Bundle.BundleEntryComponent createImmunizationBundleEntry(Immunization immunization) {
        return new Bundle.BundleEntryComponent()
                .setResource(immunization)
                .setFullUrl("urn:uuid:" + immunization.getId());
    }
}
