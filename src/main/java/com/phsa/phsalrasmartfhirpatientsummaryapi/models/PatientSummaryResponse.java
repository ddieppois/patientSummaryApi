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
    private String managingOrganizationId;
    private PractitionerData practitionerData;
    private List<AllergiesIntoleranceData> allergiesIntoleranceData;
    private List<ProcedureData> procedureData;
    private ImmunizationDataList immunizationData;
    private MedicationData medicationData;
    private List<ProblemData> problemData;
    private OrganizationData organizationData;
    private List<SocialHistoryData> socialHistoryData;
    private String familyHistoryData;
    private String advancedDirectivesData;
    private List<CurrentClinicalStatusData> currentClinicalStatusData;
    private String fhirRecipient;
    private String contextLaunchCode;

    public PatientSummaryResponse(String patientId) {
        this.patientId = patientId;
    }
}
