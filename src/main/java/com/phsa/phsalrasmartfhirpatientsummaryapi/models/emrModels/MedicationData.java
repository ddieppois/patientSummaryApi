package com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels;

import lombok.Data;

import java.util.List;

@Data
public class MedicationData {
    private List<MedicationStatementData> medicationStatementList;
    private boolean blisterPack;
    private String note;
}
