package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ImmunizationData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class ImmunizationPhsaDataService {

    @Value("${phsa.fhir.server.base.url}")
    private String serverBaseUrl;

    @Value("${phsa.fhir.endpoint.immunization}")
    private String immunizationEndpoint;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    protected static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    public ImmunizationPhsaDataService(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    public List<ImmunizationData> retrieveImmunizationData(String patientPhn, String authorizationHeader) {
        String fullUrl = serverBaseUrl + immunizationEndpoint + "?patient="
                + extractNumericId(patientPhn);
        log.info("Requesting immunization data from URL: {}", fullUrl);

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authorizationHeader);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(fullUrl, HttpMethod.GET, entity, String.class);

            return mapResponseToImmunizationData(response.getBody());

        } catch (RestClientException e) {
            log.error("Error occurred while making REST call: {}", e.getMessage());
        } catch (Exception e) {
            log.error("An unexpected error occurred: {}", e.getMessage());
        }
        return null;
    }

    private List<ImmunizationData> mapResponseToImmunizationData(String response) {
        List<ImmunizationData> immunizationDataList = new ArrayList<>();

        try {
            JsonNode rootNode = objectMapper.readTree(response);
            JsonNode entries = rootNode.path("entry");

            if (entries.isArray()) {
                for (JsonNode entry : entries) {
                    JsonNode resource = entry.path("resource");

                    ImmunizationData immunizationData = new ImmunizationData();
                    immunizationData.setAgent(resource.path("vaccineCode").path("text").asText());
                    immunizationData.setImmunizationId(resource.path("id").asText());

                    String occurrenceDate = resource.path("occurrenceDateTime").asText();
                    if (!occurrenceDate.isEmpty()) {
                        immunizationData.setDateAdministered(LocalDate.parse(occurrenceDate, DATE_FORMATTER));
                    }

                    immunizationDataList.add(immunizationData);
                }
            }
        } catch (Exception e) {
            log.error("An error occurred while mapping response to ImmunizationData: {}", e.getMessage());
            throw new RuntimeException("Failed to map response to ImmunizationData", e);
        }

        return immunizationDataList;
    }

    public static String extractNumericId(String input) {
        if (input == null) {
            return "";
        }
        return input.replaceAll("[^\\d]", "");
    }
}
