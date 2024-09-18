package com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels;

import lombok.Data;

import java.time.LocalDate;

@Data
public class ProblemData {
    private String conditionId;
    private String problem;
    private LocalDate onsetDate;
    private String note;
    private boolean active;
}
