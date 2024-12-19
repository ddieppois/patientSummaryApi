package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Observation;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.FULL_URL_BASE;

@Slf4j
@Service
public class ObservationBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    public ObservationBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        try {
            // Attempt to retrieve all observations for the patient
            List<Observation> observations = emrResourcesRequestService.getObservationsForPatient(patientSummaryResponse.getPatientId(), authorizationHeader);

            // Transform the observations into BundleEntryComponents
            return observations.stream()
                    .map(this::createObservationEntry)
                    .collect(Collectors.toList());
        } catch (Exception ex) {
            // Log the error and return an empty list to prevent failure
            log.error("Failed to retrieve observations for patient ID {}: {}", patientSummaryResponse.getPatientId(), ex.getMessage());
            return List.of();
        }
    }

    private Bundle.BundleEntryComponent createObservationEntry(Observation observation) {
        // Generate the full URL for the Observation resource
        String fullUrl = FULL_URL_BASE + "Observation/" + observation.getId();

        // Create the bundle entry
        return new Bundle.BundleEntryComponent()
                .setFullUrl(fullUrl)
                .setResource(observation);
    }
}
