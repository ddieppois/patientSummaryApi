package com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.SocialHistoryTypeEnum;
import lombok.Data;

@Data
public class SocialHistoryData {
    private String observationId;
    private SocialHistoryTypeEnum socialHistoryType;
    private String text;
    private String note;
}
