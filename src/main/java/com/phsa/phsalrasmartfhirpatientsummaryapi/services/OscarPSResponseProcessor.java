package com.phsa.phsalrasmartfhirpatientsummaryapi.services;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.*;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.local.AllergiesIntoleranceLocalEmrDataService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.local.ObservationLocalEmrDataService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.local.OrganizationLocalEmrDataService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.phsa.ImmunizationPhsaDataService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class OscarPSResponseProcessor {

    private final PatientEmrDataService patientEmrDataService;
//    private final PractitionerEmrDataService practitionerEmrDataService;
//    private final OrganizationLocalEmrDataService organizationLocalEmrDataService;
//    private final AllergiesIntoleranceLocalEmrDataService allergiesIntoleranceEmrDataService;
    private final AllergiesIntoleranceEmrDataService allergiesIntoleranceEmrDataService;
    private final ProcedureErmDataService procedureErmDataService;
    private final MedicationEmrDataService medicationEmrDataService;
    private final ProblemEmrDataService problemEmrDataService;
//    private final ImmunizationEmrDataService immunizationEmrDataService;
//    private final ObservationLocalEmrDataService observationLocalEmrDataService;

    public PatientSummaryResponse processPatientSummaryResponse(String patientId, String authorizationHeader) {
        PatientSummaryResponse patientSummaryResponse = new PatientSummaryResponse(patientId);
        patientEmrDataService.processData(patientSummaryResponse, authorizationHeader);
//        practitionerEmrDataService.processData(patientSummaryResponse, authorizationHeader);
//        organizationLocalEmrDataService.processData(patientSummaryResponse, authorizationHeader);
        allergiesIntoleranceEmrDataService.processData(patientSummaryResponse, authorizationHeader);
        procedureErmDataService.processData(patientSummaryResponse, authorizationHeader);
        medicationEmrDataService.processData(patientSummaryResponse, authorizationHeader);
        problemEmrDataService.processData(patientSummaryResponse, authorizationHeader);
//        observationLocalEmrDataService.processData(patientSummaryResponse, authorizationHeader);
//        immunizationEmrDataService.processData(patientSummaryResponse, authorizationHeader);

        return patientSummaryResponse;
    }
}
