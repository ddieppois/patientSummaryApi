package com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels;

import lombok.Data;

import java.time.LocalDate;

@Data
public class MedicationStatementData {
    private String medicationId;
    private String medication;
    private String din;
    private String display;
    private Double dose;
    private String route;
    private String unit;
    private String frequency;
    private boolean prn;
    private String indication;
    private LocalDate startDate;
    private LocalDate endDate;
}
