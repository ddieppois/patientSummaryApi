package com.phsa.phsalrasmartfhirpatientsummaryapi.models;

import lombok.Getter;

@Getter
public enum FhirRecipient {
    ISLAND_HEALTH("Island Health", "https://health.gov.bc.ca/fhir/NamingSystem/ca-bc-plr-ipc", "IPC.00183454.BC.PRS");

    private final String name;
    private final String system;
    private final String value;

    FhirRecipient(String name, String system, String value) {
        this.name = name;
        this.system = system;
        this.value = value;
    }

    public static FhirRecipient fromName(String name) {
        for (FhirRecipient fhirRecipient : FhirRecipient.values()) {
            if (fhirRecipient.getName().equals(name)) {
                return fhirRecipient;
            }
        }
        return null;
    }
}
