package com.phsa.phsalrasmartfhirpatientsummaryapi.models;

import lombok.Getter;
import java.util.Arrays;
import java.util.Optional;

@Getter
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

    @Override
    public String toString() {
        return display + " (" + code + ")";
    }

    /**
     * Finds the corresponding SocialHistoryTypeEnum based on the provided LOINC code.
     *
     * @param code The LOINC code to match.
     * @return Optional containing the matching enum, or empty if not found.
     */
    public static Optional<SocialHistoryTypeEnum> fromCode(String code) {
        return Arrays.stream(values())
                .filter(type -> type.code.equals(code))
                .findFirst();
    }
}
