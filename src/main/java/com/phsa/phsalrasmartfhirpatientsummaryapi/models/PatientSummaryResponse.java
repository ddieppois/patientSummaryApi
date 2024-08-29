package com.phsa.phsalrasmartfhirpatientsummaryapi.models;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.oscarModels.AllergiesIntoleranceData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.oscarModels.PatientDemographicData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.oscarModels.PractitionerData;
import lombok.Data;

import java.util.List;

@Data
public class PatientSummaryResponse {
    private String patientId;
    private PatientDemographicData patientDemographicData;
    private String practitionerId;
    private PractitionerData practitionerData;
    private List<AllergiesIntoleranceData> allergiesIntoleranceData;

    public PatientSummaryResponse(String patientId) {
        this.patientId = patientId;
    }
}
