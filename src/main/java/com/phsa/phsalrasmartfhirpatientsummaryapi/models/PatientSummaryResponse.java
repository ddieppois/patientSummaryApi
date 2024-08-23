package com.phsa.phsalrasmartfhirpatientsummaryapi.models;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.oscarModels.PatientDemographicData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.oscarModels.PractitionerData;
import lombok.Data;

@Data
public class PatientSummaryResponse {
    private String patientId;
    private PatientDemographicData patientDemographicData;
    private String practitionerId;
    private PractitionerData practitionerData;

    public PatientSummaryResponse(String patientId) {
        this.patientId = patientId;
    }
}
