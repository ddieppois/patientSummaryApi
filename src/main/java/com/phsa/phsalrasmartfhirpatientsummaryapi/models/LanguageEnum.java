package com.phsa.phsalrasmartfhirpatientsummaryapi.models;

import lombok.Getter;

@Getter
public enum LanguageEnum {
    ENGLISH("en", "English", "english"),
    FRENCH("fr", "French", "french"),
    OTHER("other", "Other", "other");

    private final String code;
    private final String display;
    private final String formvalue;

    LanguageEnum(String code, String display, String formvalue) {
        this.code = code;
        this.display = display;
        this.formvalue = formvalue;
    }

    public static LanguageEnum fromString(String value) {
        if (value == null) {
            return null;
        }

        return switch (value) {
            case "english" -> LanguageEnum.ENGLISH;
            case "french" -> LanguageEnum.FRENCH;
            default -> null;
        };
    }
}
