package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrServices;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;

public interface EmrDataService {
    void processData(PatientSummaryResponse patientSummaryResponse, String authorizationHeader);
}
