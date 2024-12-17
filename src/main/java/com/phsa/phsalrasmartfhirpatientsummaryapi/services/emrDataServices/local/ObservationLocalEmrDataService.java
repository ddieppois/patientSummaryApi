package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.local;

import com.fasterxml.jackson.databind.JsonNode;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.SocialHistoryTypeEnum;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.CurrentClinicalStatusData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.FamilyHistoryData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.SocialHistoryData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.AbstractEmrDataService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrDataService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class ObservationLocalEmrDataService extends AbstractEmrDataService implements EmrDataService {

    public ObservationLocalEmrDataService(EmrFhirProperties emrFhirProperties, RestTemplate restTemplate) {
        super(emrFhirProperties, restTemplate);
    }

    @Override
    public void processData(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        String fullUrl = emrFhirProperties.getServerBaseUrl()
                + emrFhirProperties.getObservationEndpoint()
                + "?" + emrFhirProperties.getPatientParameter() + "=" + patientSummaryResponse.getPatientId();
        log.info("Requesting observation data from URL: {}", fullUrl);

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authorizationHeader);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(fullUrl, HttpMethod.GET, entity, String.class);
            mapResponseToObservationData(response.getBody(), patientSummaryResponse);
        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("HTTP error occurred: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
        } catch (RestClientException e) {
            log.error("Error occurred while making REST call: {}", e.getMessage());
        } catch (Exception e) {
            log.error("An unexpected error occurred: {}", e.getMessage());
        }
    }

    private void mapResponseToObservationData(String response, PatientSummaryResponse patientSummaryResponse) {
        try {
            JsonNode rootNode = objectMapper.readTree(response);
            JsonNode entries = rootNode.path("entry");

            // Initialize lists
            List<SocialHistoryData> socialHistoryList = new ArrayList<>();
            List<FamilyHistoryData> familyHistoryList = new ArrayList<>();
            List<CurrentClinicalStatusData> clinicalStatusList = new ArrayList<>();

            if (entries.isArray()) {
                for (JsonNode entry : entries) {
                    JsonNode resource = entry.path("resource");
                    String categoryCode = resource.path("category").get(0).path("coding").get(0).path("code").asText();
                    String loincCode = resource.path("code").path("coding").get(0).path("code").asText();
                    String valueString = resource.path("valueString").asText();
                    String observationId = resource.path("id").asText();

                    // Extract note if present
                    String noteText = "";
                    JsonNode noteArray = resource.path("note");
                    if (noteArray.isArray() && !noteArray.isEmpty()) {
                        noteText = noteArray.get(0).path("text").asText();
                    }

                    // Map Social History
                    if ("social-history".equals(categoryCode)) {
                        SocialHistoryData socialHistoryData = new SocialHistoryData();
                        socialHistoryData.setObservationId(observationId);
                        socialHistoryData.setNote(noteText);

                        switch (loincCode) {
                            case "72166-2": // Tobacco smoking status
                                socialHistoryData.setSocialHistoryType(SocialHistoryTypeEnum.SMOKING_STATUS);
                                socialHistoryData.setText(valueString);
                                break;
                            case "74013-4": // Alcohol use
                                socialHistoryData.setSocialHistoryType(SocialHistoryTypeEnum.ALCOHOL_USE);
                                socialHistoryData.setText(valueString);
                                break;
                            default:
                                log.warn("Unhandled Social History LOINC code: {}", loincCode);
                                socialHistoryData.setSocialHistoryType(null);
                                socialHistoryData.setText(valueString);
                        }

                        socialHistoryList.add(socialHistoryData);
                    }

                    // Map Family History
                    if ("54117-3".equals(loincCode)) { // Family history of disease
                        FamilyHistoryData familyHistoryData = new FamilyHistoryData();
                        familyHistoryData.setObservationId(observationId);
                        familyHistoryData.setNote(valueString);
                        familyHistoryList.add(familyHistoryData);
                    }

                    // Map Current Clinical Status
                    if ("exam".equals(categoryCode) && "11450-4".equals(loincCode)) { // Current Clinical Status
                        CurrentClinicalStatusData clinicalStatusData = new CurrentClinicalStatusData();
                        clinicalStatusData.setObservationId(observationId);
                        clinicalStatusData.setNote(valueString);
                        clinicalStatusList.add(clinicalStatusData);
                    }
                }
            }

            // Set mapped data into the PatientSummaryResponse
            patientSummaryResponse.setSocialHistoryData(socialHistoryList);
            patientSummaryResponse.setFamilyHistoryData(familyHistoryList);
            patientSummaryResponse.setCurrentClinicalStatusData(clinicalStatusList);

        } catch (Exception e) {
            log.error("Failed to map observation data: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to map observation data", e);
        }
    }

}
