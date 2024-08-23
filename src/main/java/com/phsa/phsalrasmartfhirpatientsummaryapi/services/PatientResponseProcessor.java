package com.phsa.phsalrasmartfhirpatientsummaryapi.services;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.oscarServices.PatientOscarDataService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.oscarServices.PractitionerOscarDataService;
import org.springframework.stereotype.Service;

@Service
public class PatientResponseProcessor {

    private PatientOscarDataService patientOscarDataService;
    private PractitionerOscarDataService practitionerOscarDataService;

    public PatientResponseProcessor(PatientOscarDataService patientOscarDataService,
                                    PractitionerOscarDataService practitionerOscarDataService) {
        this.patientOscarDataService = patientOscarDataService;
        this.practitionerOscarDataService = practitionerOscarDataService;
    }

    public PatientSummaryResponse processPatientSummaryResponse(String patientId, String authorizationHeader) {
        PatientSummaryResponse patientSummaryResponse = new PatientSummaryResponse(patientId);
        patientOscarDataService.processData(patientSummaryResponse, authorizationHeader);
        practitionerOscarDataService.processData(patientSummaryResponse, authorizationHeader);
        return patientSummaryResponse;
    }
}
