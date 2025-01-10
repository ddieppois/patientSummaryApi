package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.SocialHistoryTypeEnum;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.SocialHistoryData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.*;

@Slf4j
@Service
public class ObservationBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    public ObservationBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        List<Bundle.BundleEntryComponent> observationEntries = new ArrayList<>();
        List<SocialHistoryData> socialHistoryDataList = patientSummaryResponse.getSocialHistoryData();

        if (socialHistoryDataList == null || socialHistoryDataList.isEmpty()) {
            log.warn("No social history data available for patient ID: {}", patientSummaryResponse.getPatientId());
            return observationEntries;
        }

        int counter = 0;
        // Process only SMOKING_STATUS and ALCOHOL_USE
        for (SocialHistoryData socialHistoryData : socialHistoryDataList) {
            if (socialHistoryData.getSocialHistoryType() == SocialHistoryTypeEnum.SMOKING_STATUS ||
                    socialHistoryData.getSocialHistoryType() == SocialHistoryTypeEnum.ALCOHOL_USE) {

                Observation observation = createNewObservation(socialHistoryData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), counter++);

                Bundle.BundleEntryComponent observationEntry = new Bundle.BundleEntryComponent()
                        .setFullUrl(observation.getId())
                        .setResource(observation);

                observationEntries.add(observationEntry);
            }
        }

        return observationEntries;
    }

    private Observation createNewObservation(SocialHistoryData socialHistoryData, String patientId, String patientFullName, int counter) {
        Observation observation = new Observation();
        observation.setId(FULL_URL_BASE + "/Observation/" + counter);

        // Set meta profile based on the social history type
        if (socialHistoryData.getSocialHistoryType() == SocialHistoryTypeEnum.SMOKING_STATUS) {
            observation.getMeta().addProfile("http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/observation-tobaccouse-ca-ps");
        } else if (socialHistoryData.getSocialHistoryType() == SocialHistoryTypeEnum.ALCOHOL_USE) {
            observation.getMeta().addProfile("http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/observation-alcoholuse-ca-ps");
        }

        // Set status
        observation.setStatus(Observation.ObservationStatus.FINAL);

        // Set category
        observation.addCategory(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(
                new Coding(OBSERVATION_CATEGORY_URL, OBSERVATION_SOCIAL_HISTORY_CODE, OBSERVATION_SOCIAL_HISTORY_DISPLAY)
        ));

        // Set code based on social history type
        Coding codeCoding = new Coding();
        if (socialHistoryData.getSocialHistoryType() == SocialHistoryTypeEnum.SMOKING_STATUS) {
            codeCoding.setSystem(LOINC_SYSTEM)
                    .setCode(SocialHistoryTypeEnum.SMOKING_STATUS.getCode())
                    .setDisplay(SocialHistoryTypeEnum.SMOKING_STATUS.getDisplay());
        } else if (socialHistoryData.getSocialHistoryType() == SocialHistoryTypeEnum.ALCOHOL_USE) {
            codeCoding.setSystem(LOINC_SYSTEM)
                    .setCode(SocialHistoryTypeEnum.ALCOHOL_USE.getCode())
                    .setDisplay(SocialHistoryTypeEnum.ALCOHOL_USE.getDisplay());
        }
        observation.setCode(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(codeCoding));

        // Set patient reference
        observation.setSubject(new Reference(FULL_URL_BASE + "/Patient/" + patientId).setDisplay(patientFullName));

        // Add notes
        if (socialHistoryData.getNote() != null && !socialHistoryData.getNote().isEmpty()) {
            observation.addNote().setText(socialHistoryData.getNote());
        }

        // Set the text as valueString
        if (socialHistoryData.getText() != null && !socialHistoryData.getText().isEmpty()) {
            observation.setValue(new StringType(socialHistoryData.getText()));
        }

        // Set effective date with timezone
        ZonedDateTime now = ZonedDateTime.now();
        observation.setEffective(new DateTimeType(now.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)));

        // Set narrative text
        observation.getText().setStatus(Narrative.NarrativeStatus.ADDITIONAL)
                .setDivAsString("<div xmlns=\"http://www.w3.org/1999/xhtml\">Narrative goes here</div>");

        return observation;
    }
}
