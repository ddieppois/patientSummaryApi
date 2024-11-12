package com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels;

import lombok.Data;

import java.time.LocalDate;

@Data
public class PatientDemographicData {
    private String patientId;
    private String lastName;
    private String firstName;
    private String nameUsed;
    private LocalDate dob;
    private String gender;
    private String genderIdentity;
    private String healthNumber;
    private String cellPhone;
    private String homePhone;
    private String email;
    private String preferredLanguage;
    private boolean interpreterNeeded;
    private String addressLine;
    private String city;
    private String state;
    private String postalCode;
    private String country;
    private String familyContact;
    private String relationship;
    private String familyPhone;
    private String notes;
    private String familyDoctorReference;
    private String defaultDoctorReference;
}
