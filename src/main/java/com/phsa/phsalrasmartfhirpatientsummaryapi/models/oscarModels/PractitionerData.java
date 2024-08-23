package com.phsa.phsalrasmartfhirpatientsummaryapi.models.oscarModels;

import lombok.Data;

@Data
public class PractitionerData {
    private String lastName;
    private String firstName;
    private String msp;
    private String qualification;
    private String phone;
    private boolean primaryCareProvider;
    private String address;
    private String fax;
}
