package com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels;

import lombok.Data;

import java.time.LocalDate;

@Data
public class AllergiesIntoleranceData {
    private String id;
    private String allergen;
    private String reaction;
    private LocalDate dateIdentified;
}
