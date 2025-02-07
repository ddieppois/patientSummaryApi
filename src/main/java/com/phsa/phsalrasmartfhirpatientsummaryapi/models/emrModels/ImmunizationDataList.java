package com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels;

import lombok.Data;

import java.util.List;

@Data
public class ImmunizationDataList {
    private List<ImmunizationData> immunizationDataList;
    private String note;
}
