package com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels;

import lombok.Data;

import java.time.LocalDate;

@Data
public class ProcedureData {
    private String procedureId;
    private String procedure;
    private LocalDate datePerformed;
    private String note;
}
