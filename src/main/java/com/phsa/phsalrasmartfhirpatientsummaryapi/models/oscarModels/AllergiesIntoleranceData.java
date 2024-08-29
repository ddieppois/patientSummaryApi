package com.phsa.phsalrasmartfhirpatientsummaryapi.models.oscarModels;

import lombok.Data;

import java.time.LocalDate;

@Data
public class AllergiesIntoleranceData {
    private String allergen;
    private String reaction;
    private LocalDate dateIdentified;
}
