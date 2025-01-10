package com.phsa.phsalrasmartfhirpatientsummaryapi.models;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AdditionalNoteBundleSection {
    private String familyHistoryNote;
    private String advancedDirectivesNote;
}
