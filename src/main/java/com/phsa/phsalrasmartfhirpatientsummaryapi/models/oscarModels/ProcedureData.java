package com.phsa.phsalrasmartfhirpatientsummaryapi.models.oscarModels;

import lombok.Data;

import java.time.LocalDate;

@Data
public class ProcedureData {
    private String procedure;
    private LocalDate datePerformed;
    private String note;
}
