package com.phsa.phsalrasmartfhirpatientsummaryapi.services;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.oscarServices.AllergiesIntoleranceOscarDataService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.oscarServices.PatientOscarDataService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.oscarServices.PractitionerOscarDataService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.oscarServices.ProcedureErmDataService;
import org.springframework.stereotype.Service;

@Service
public class PatientResponseProcessor {

    private PatientOscarDataService patientOscarDataService;
    private PractitionerOscarDataService practitionerOscarDataService;
    private AllergiesIntoleranceOscarDataService allergiesIntoleranceOscarDataService;
    private ProcedureErmDataService procedureErmDataService;

    public PatientResponseProcessor(PatientOscarDataService patientOscarDataService,
                                    PractitionerOscarDataService practitionerOscarDataService,
                                    AllergiesIntoleranceOscarDataService allergiesIntoleranceOscarDataService,
                                    ProcedureErmDataService procedureErmDataService) {
        this.patientOscarDataService = patientOscarDataService;
        this.practitionerOscarDataService = practitionerOscarDataService;
        this.allergiesIntoleranceOscarDataService = allergiesIntoleranceOscarDataService;
        this.procedureErmDataService = procedureErmDataService;
    }

    public PatientSummaryResponse processPatientSummaryResponse(String patientId, String authorizationHeader) {
        PatientSummaryResponse patientSummaryResponse = new PatientSummaryResponse(patientId);
        patientOscarDataService.processData(patientSummaryResponse, authorizationHeader);
        practitionerOscarDataService.processData(patientSummaryResponse, authorizationHeader);
        allergiesIntoleranceOscarDataService.processData(patientSummaryResponse, authorizationHeader);
        procedureErmDataService.processData(patientSummaryResponse, authorizationHeader);
        return patientSummaryResponse;
    }
}
