package com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels;

import lombok.Data;

import java.time.LocalDate;

@Data
public class ImmunizationData {
    private String immunizationId;
    private String agent;
    private LocalDate dateAdministered;
}
