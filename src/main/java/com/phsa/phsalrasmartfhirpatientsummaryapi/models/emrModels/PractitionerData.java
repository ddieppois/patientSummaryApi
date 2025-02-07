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
    private String addressLine;
    private String city;
    private String state;
    private String postalCode;
    private String country;
    private String fax;
    private String notes;
}
