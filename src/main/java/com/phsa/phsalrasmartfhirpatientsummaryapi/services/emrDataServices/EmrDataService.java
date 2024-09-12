package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;

public interface EmrDataService {
    void processData(PatientSummaryResponse patientSummaryResponse, String authorizationHeader);
}
