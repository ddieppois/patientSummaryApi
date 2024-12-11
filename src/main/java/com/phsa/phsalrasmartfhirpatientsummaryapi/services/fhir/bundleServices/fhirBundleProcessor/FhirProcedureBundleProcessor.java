package com.phsa.phsalrasmartfhirpatientsummaryapi.services.fhir.bundleServices.fhirBundleProcessor;

import com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors.AbstractBundleProcessor;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Procedure;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class FhirProcedureBundleProcessor extends AbstractBundleProcessor implements FhirBundleProcessors {

    public FhirProcedureBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(String patientId) {
        // Retrieve all Procedure resources for the given patient
        List<Procedure> procedures = emrResourcesRequestService.getProceduresForPatient(patientId, null);

        if (procedures.isEmpty()) {
            return List.of();
        }

        // Convert each Procedure resource to a BundleEntryComponent
        return procedures.stream()
                .map(this::createProcedureBundleEntry)
                .collect(Collectors.toList());
    }

    private Bundle.BundleEntryComponent createProcedureBundleEntry(Procedure procedure) {
        return new Bundle.BundleEntryComponent()
                .setResource(procedure)
                .setFullUrl("urn:uuid:" + procedure.getId());
    }
}
