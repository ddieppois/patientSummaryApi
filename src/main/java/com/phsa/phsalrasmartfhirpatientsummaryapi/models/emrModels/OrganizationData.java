package com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels;

import lombok.Data;

@Data
public class OrganizationData {
    private String organizationId;
    private String name;
    private String typeOfOrganization;
    private String phone;
    private String email;
    private String addressLine;
    private String city;
    private String state;
    private String postalCode;
    private String country;
    private String notes;
}
