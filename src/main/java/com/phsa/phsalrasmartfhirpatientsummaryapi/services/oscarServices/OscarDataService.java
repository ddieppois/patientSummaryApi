package com.phsa.phsalrasmartfhirpatientsummaryapi.services.oscarServices;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;

public interface OscarDataService {
    void processData(PatientSummaryResponse patientSummaryResponse, String authorizationHeader);
}
