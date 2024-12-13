package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.fasterxml.jackson.databind.JsonNode;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.AllergiesIntoleranceData;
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

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class AllergiesIntoleranceEmrDataService extends AbstractEmrDataService implements EmrDataService {

    protected static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    public AllergiesIntoleranceEmrDataService(EmrFhirProperties emrFhirProperties, RestTemplate restTemplate) {
        super(emrFhirProperties, restTemplate);
    }

    @Override
    public void processData(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        String fullUrl = emrFhirProperties.getServerBaseUrl()
                + emrFhirProperties.getAllergyIntoleranceEndpoint()
                + "?" + emrFhirProperties.getPatientParameter() + "=" + patientSummaryResponse.getPatientId();
        log.info("Requesting allergies and intolerances data from URL: {}", fullUrl);

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authorizationHeader);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(fullUrl, HttpMethod.GET, entity, String.class);
            List<AllergiesIntoleranceData> allergiesIntoleranceDataList = mapResponseToAllergiesIntoleranceData(response.getBody());

            patientSummaryResponse.setAllergiesIntoleranceData(allergiesIntoleranceDataList);

        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("HTTP error occurred: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
        } catch (RestClientException e) {
            log.error("Error occurred while making REST call: {}", e.getMessage());
        } catch (Exception e) {
            log.error("An unexpected error occurred: {}", e.getMessage());
        }
    }

    private List<AllergiesIntoleranceData> mapResponseToAllergiesIntoleranceData(String response) {
        List<AllergiesIntoleranceData> allergiesIntoleranceDataList = new ArrayList<>();

        try {
            JsonNode rootNode = objectMapper.readTree(response);
            JsonNode entries = rootNode.path("entry");

            if (entries.isArray()) {
                for (JsonNode entry : entries) {
                    JsonNode resource = entry.path("resource");
                    AllergiesIntoleranceData allergiesIntoleranceData = new AllergiesIntoleranceData();
                    allergiesIntoleranceData.setId(resource.path("id").asText());

                    // Set the allergen
                    JsonNode noteArray = resource.path("note");
                    if (noteArray.isArray() && !noteArray.isEmpty()) {
                        allergiesIntoleranceData.setAllergen(noteArray.get(0).path("text").asText());
                    }

                    // Set the reaction
                    JsonNode reactionArray = resource.path("reaction");
                    if (reactionArray.isArray() && !reactionArray.isEmpty()) {
                        JsonNode manifestationArray = reactionArray.get(0).path("manifestation");
                        if (manifestationArray.isArray() && !manifestationArray.isEmpty()) {
                            allergiesIntoleranceData.setReaction(manifestationArray.get(0).path("text").asText());
                        }
                    }

                    // Set the date identified
                    String recordedDate = resource.path("recordedDate").asText();
                    if (!recordedDate.isEmpty()) {
                        allergiesIntoleranceData.setDateIdentified(LocalDate.parse(recordedDate, DATE_FORMATTER));
                    }

                    allergiesIntoleranceDataList.add(allergiesIntoleranceData);
                }
            }

            return allergiesIntoleranceDataList;

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
