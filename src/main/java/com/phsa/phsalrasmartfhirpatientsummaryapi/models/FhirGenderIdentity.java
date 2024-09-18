package com.phsa.phsalrasmartfhirpatientsummaryapi.models;

public enum FhirGenderIdentity {
    FEMALE("446141000124107", "Female gender identity", "http://snomed.info/sct"),
    MALE("446151000124109", "Male gender identity", "http://snomed.info/sct"),
    NON_BINARY("33791000087105", "Non-binary gender identity", "http://snomed.info/sct"),
    ASKED_DECLINED("asked-declined", "Asked But Declined", "http://terminology.hl7.org/CodeSystem/data-absent-reason"),
    UNKNOWN("UNK", "Unknown", "http://terminology.hl7.org/CodeSystem/v3-NullFlavor");

    private final String code;
    private final String display;
    private final String system;

    FhirGenderIdentity(String code, String display, String system) {
        this.code = code;
        this.display = display;
        this.system = system;
    }

    public String getCode() {
        return code;
    }

    public String getDisplay() {
        return display;
    }

    public String getSystem() {
        return system;
    }

    public static FhirGenderIdentity fromString(String value) {
        if (value == null) {
            return null;
        }

        switch (value) {
            case "female":
                return FhirGenderIdentity.FEMALE;
            case "male":
                return FhirGenderIdentity.MALE;
            case "nonBinary":
                return FhirGenderIdentity.NON_BINARY;
            case "preferNotToSay":
                return FhirGenderIdentity.ASKED_DECLINED;
            case "other":
                return FhirGenderIdentity.UNKNOWN;
            default:
                return null;
        }
    }
}
