package com.phsa.phsalrasmartfhirpatientsummaryapi.models;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class PatientSummaryResponse {
    private String patientId;
    private String patientFullName;
    private PatientDemographicData patientDemographicData;
    private String practitionerId;
    private PractitionerData practitionerData;
    private List<AllergiesIntoleranceData> allergiesIntoleranceData;
    private List<ProcedureData> procedureData;
    private List<ImmunizationData> immunizationData;
    private MedicationData medicationData;
    private List<ProblemData> problemData;

    public PatientSummaryResponse(String patientId) {
        this.patientId = patientId;
    }
}
