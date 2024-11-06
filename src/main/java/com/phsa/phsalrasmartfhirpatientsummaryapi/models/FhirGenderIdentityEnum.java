package com.phsa.phsalrasmartfhirpatientsummaryapi.models;

import lombok.Getter;

@Getter
public enum FhirGenderIdentityEnum {
    FEMALE("female", "Female", "female"),
    MALE("male", "Male", "male"),
    OTHER("other", "Other", "other"),
    UNKNOWN("unknown", "Unknown", "unknown");

    private final String code;
    private final String display;
    private final String formvalue;

    FhirGenderIdentityEnum(String code, String display, String formvalue) {
        this.code = code;
        this.display = display;
        this.formvalue = formvalue;
    }

    public static FhirGenderIdentityEnum fromString(String value) {
        if (value == null) {
            return null;
        }

        switch (value) {
            case "female":
                return FhirGenderIdentityEnum.FEMALE;
            case "male":
                return FhirGenderIdentityEnum.MALE;
            case "unknown":
                return FhirGenderIdentityEnum.OTHER;
            case "other":
                return FhirGenderIdentityEnum.UNKNOWN;
            default:
                return null;
        }
    }
}
