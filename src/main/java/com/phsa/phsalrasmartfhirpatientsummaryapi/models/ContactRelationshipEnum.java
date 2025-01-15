package com.phsa.phsalrasmartfhirpatientsummaryapi.models;

import lombok.Getter;

@Getter
public enum ContactRelationshipEnum {
    BILLING_CONTACT_PERSON("BP", "Billing contact person"),
    CONTACT_PERSON("CP", "Contact person"),
    EMERGENCY_CONTACT_PERSON("EP", "Emergency contact person"),
    PERSON_PREPARING_REFERRAL("PR", "Person preparing referral"),
    EMPLOYER("E", "Employer"),
    EMERGENCY_CONTACT("C", "Emergency Contact"),
    FEDERAL_AGENCY("F", "Federal Agency"),
    INSURANCE_COMPANY("I", "Insurance Company"),
    NEXT_OF_KIN("N", "Next-of-Kin"),
    STATE_AGENCY("S", "State Agency"),
    UNKNOWN("U", "Unknown");

    private final String code;
    private final String display;

    ContactRelationshipEnum(String code, String display) {
        this.code = code;
        this.display = display;
    }

    public static ContactRelationshipEnum fromCode(String value) {
        if (value == null) {
            return null;
        }

        for (ContactRelationshipEnum relationship : ContactRelationshipEnum.values()) {
            if (relationship.code.equalsIgnoreCase(value)) {
                return relationship;
            }
        }
        return null;
    }
}
