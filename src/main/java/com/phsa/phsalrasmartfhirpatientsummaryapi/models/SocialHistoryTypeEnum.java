package com.phsa.phsalrasmartfhirpatientsummaryapi.models;

public enum SocialHistoryTypeEnum {
    SMOKING_STATUS("72166-2", "Tobacco smoking status"),
    ALCOHOL_USE("74013-4", "Alcoholic drinks per day"),
    RISK_NOTES("N/A", "Social Risks");

    private final String code;
    private final String display;

    SocialHistoryTypeEnum(String code, String display) {
        this.code = code;
        this.display = display;
    }

    public String getCode() {
        return code;
    }

    public String getDisplay() {
        return display;
    }

    @Override
    public String toString() {
        return display + " (" + code + ")";
    }
}
