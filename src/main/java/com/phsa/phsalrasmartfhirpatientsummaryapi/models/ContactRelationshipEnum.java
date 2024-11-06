package com.phsa.phsalrasmartfhirpatientsummaryapi.models;

import lombok.Getter;

@Getter
public enum ContactRelationshipEnum {
    AUNT("419161000", "Aunt", "Aunt"),
    BROTHER("27733009", "Brother", "Brother"),
    DAUGHTER("3225007", "Daughter", "Daughter"),
    FATHER("72704001", "Father", "Father"),
    GRANDFATHER("446971000124109", "GrandFather", "GrandFather"),
    GRANDMOTHER("447191000124102", "GrandMother", "GrandMother"),
    GUARANTOR("4302006", "Guarantor", "Guarantor"),
    GUARDIAN("278999002", "Guardian", "Guardian"),
    HUSBAND("15033005", "Husband", "Husband"),
    MOTHER("72705000", "Mother", "Mother"),
    NEXT_OF_KIN("453431000124106", "Next of Kin", "NextOfKin"),
    PARENT("6736007", "Parent", "Parent"),
    PARTNER("125676002", "Partner", "Partner"),
    SISTER("27731007", "Sister", "Sister"),
    SON("51440002", "Son", "Son"),
    UNCLE("419620001", "Uncle", "Uncle"),
    WIFE("255407002", "Wife", "Wife");

    private final String code;
    private final String display;
    private final String formValue;

    ContactRelationshipEnum(String code, String display, String formValue) {
        this.code = code;
        this.display = display;
        this.formValue = formValue;
    }

    public static ContactRelationshipEnum fromFormValue(String value) {
        if (value == null) {
            return null;
        }

        for (ContactRelationshipEnum relationship : ContactRelationshipEnum.values()) {
            if (relationship.formValue.equalsIgnoreCase(value)) {
                return relationship;
            }
        }
        return null;
    }
}
