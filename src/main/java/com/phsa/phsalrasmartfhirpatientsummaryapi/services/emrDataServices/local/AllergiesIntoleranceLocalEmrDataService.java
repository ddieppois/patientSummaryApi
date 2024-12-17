package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.local;

import com.fasterxml.jackson.databind.JsonNode;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.AllergiesIntoleranceData;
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

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class AllergiesIntoleranceLocalEmrDataService extends AbstractEmrDataService implements EmrDataService {

    protected static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    public AllergiesIntoleranceLocalEmrDataService(EmrFhirProperties emrFhirProperties, RestTemplate restTemplate) {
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

                    // Initialize the AllergiesIntoleranceData model
                    AllergiesIntoleranceData allergiesIntoleranceData = new AllergiesIntoleranceData();

                    // Set ID
                    allergiesIntoleranceData.setId(resource.path("id").asText());

                    // Set allergen from code.coding.display
                    JsonNode codeNode = resource.path("code").path("coding");
                    if (codeNode.isArray() && codeNode.size() > 0) {
                        allergiesIntoleranceData.setAllergen(codeNode.get(0).path("display").asText());
                    }

                    // Set reaction from reaction.manifestation.coding.display
                    JsonNode reactionArray = resource.path("reaction");
                    if (reactionArray.isArray() && !reactionArray.isEmpty()) {
                        JsonNode manifestationArray = reactionArray.get(0).path("manifestation");
                        if (manifestationArray.isArray() && !manifestationArray.isEmpty()) {
                            JsonNode codingArray = manifestationArray.get(0).path("coding");
                            if (codingArray.isArray() && !codingArray.isEmpty()) {
                                allergiesIntoleranceData.setReaction(codingArray.get(0).path("display").asText());
                            }
                        }
                    }

                    // Set onset date if available
                    String onsetDateTime = resource.path("onsetDateTime").asText();
                    if (!onsetDateTime.isEmpty()) {
                        allergiesIntoleranceData.setDateIdentified(LocalDate.parse(onsetDateTime, DATE_FORMATTER));
                    }

                    // Add the processed data to the list
                    allergiesIntoleranceDataList.add(allergiesIntoleranceData);
                }
            }
        } catch (Exception e) {
            log.error("Failed to map response to AllergiesIntoleranceData: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to map response to AllergiesIntoleranceData", e);
        }

        return allergiesIntoleranceDataList;
    }

}
