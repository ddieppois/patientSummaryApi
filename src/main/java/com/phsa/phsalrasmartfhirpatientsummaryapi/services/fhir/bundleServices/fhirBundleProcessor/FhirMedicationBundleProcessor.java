package com.phsa.phsalrasmartfhirpatientsummaryapi.services.fhir.bundleServices.fhirBundleProcessor;

import com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors.AbstractBundleProcessor;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.MedicationStatement;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class FhirMedicationBundleProcessor extends AbstractBundleProcessor implements FhirBundleProcessors {

    public FhirMedicationBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(String patientId) {
        // Retrieve all MedicationStatement resources for the given patient
        List<MedicationStatement> medicationStatements = emrResourcesRequestService.getMedicationStatementsForPatient(patientId, null);

        if (medicationStatements.isEmpty()) {
            return List.of();
        }

        // Convert each MedicationStatement resource to a BundleEntryComponent
        return medicationStatements.stream()
                .map(this::createMedicationBundleEntry)
                .collect(Collectors.toList());
    }

    private Bundle.BundleEntryComponent createMedicationBundleEntry(MedicationStatement medicationStatement) {
        return new Bundle.BundleEntryComponent()
                .setResource(medicationStatement)
                .setFullUrl("urn:uuid:" + medicationStatement.getId());
    }
}
