package com.phsa.phsalrasmartfhirpatientsummaryapi.services;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.*;
import org.springframework.stereotype.Service;

@Service
public class PatientResponseProcessor {

    private PatientEmrDataService patientEmrDataService;
    private PractitionerEmrDataService practitionerEmrDataService;
    private AllergiesIntoleranceEmrDataService allergiesIntoleranceEmrDataService;
    private ProcedureErmDataService procedureErmDataService;
    private MedicationEmrDataService medicationEmrDataService;
    private ProblemEmrDataService problemEmrDataService;

    public PatientResponseProcessor(PatientEmrDataService patientEmrDataService,
                                    PractitionerEmrDataService practitionerEmrDataService,
                                    AllergiesIntoleranceEmrDataService allergiesIntoleranceEmrDataService,
                                    ProcedureErmDataService procedureErmDataService,
                                    MedicationEmrDataService medicationEmrDataService,
                                    ProblemEmrDataService problemEmrDataService) {
        this.patientEmrDataService = patientEmrDataService;
        this.practitionerEmrDataService = practitionerEmrDataService;
        this.allergiesIntoleranceEmrDataService = allergiesIntoleranceEmrDataService;
        this.procedureErmDataService = procedureErmDataService;
        this.medicationEmrDataService = medicationEmrDataService;
        this.problemEmrDataService = problemEmrDataService;
    }

    public PatientSummaryResponse processPatientSummaryResponse(String patientId, String authorizationHeader) {
        PatientSummaryResponse patientSummaryResponse = new PatientSummaryResponse(patientId);
        patientEmrDataService.processData(patientSummaryResponse, authorizationHeader);
        practitionerEmrDataService.processData(patientSummaryResponse, authorizationHeader);
        allergiesIntoleranceEmrDataService.processData(patientSummaryResponse, authorizationHeader);
        procedureErmDataService.processData(patientSummaryResponse, authorizationHeader);
        medicationEmrDataService.processData(patientSummaryResponse, authorizationHeader);
        problemEmrDataService.processData(patientSummaryResponse, authorizationHeader);
        return patientSummaryResponse;
    }
}
