package com.phsa.phsalrasmartfhirpatientsummaryapi.services;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrServices.AllergiesIntoleranceEmrDataService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrServices.PatientEmrDataService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrServices.PractitionerEmrDataService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrServices.ProcedureErmDataService;
import org.springframework.stereotype.Service;

@Service
public class PatientResponseProcessor {

    private PatientEmrDataService patientEmrDataService;
    private PractitionerEmrDataService practitionerEmrDataService;
    private AllergiesIntoleranceEmrDataService allergiesIntoleranceEmrDataService;
    private ProcedureErmDataService procedureErmDataService;

    public PatientResponseProcessor(PatientEmrDataService patientEmrDataService,
                                    PractitionerEmrDataService practitionerEmrDataService,
                                    AllergiesIntoleranceEmrDataService allergiesIntoleranceEmrDataService,
                                    ProcedureErmDataService procedureErmDataService) {
        this.patientEmrDataService = patientEmrDataService;
        this.practitionerEmrDataService = practitionerEmrDataService;
        this.allergiesIntoleranceEmrDataService = allergiesIntoleranceEmrDataService;
        this.procedureErmDataService = procedureErmDataService;
    }

    public PatientSummaryResponse processPatientSummaryResponse(String patientId, String authorizationHeader) {
        PatientSummaryResponse patientSummaryResponse = new PatientSummaryResponse(patientId);
        patientEmrDataService.processData(patientSummaryResponse, authorizationHeader);
        practitionerEmrDataService.processData(patientSummaryResponse, authorizationHeader);
        allergiesIntoleranceEmrDataService.processData(patientSummaryResponse, authorizationHeader);
        procedureErmDataService.processData(patientSummaryResponse, authorizationHeader);
        return patientSummaryResponse;
    }
}
