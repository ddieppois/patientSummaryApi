package com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels;

import lombok.Data;

@Data
public class PractitionerData {
    private String practitionerId;
    private String lastName;
    private String firstName;
    private String msp;
    private ValueSetData qualification;
    private String phone;
    private String alternatePhone;
    private boolean primaryCareProvider;
    private String mrpName;
    private String address;
    private String fax;
}
