package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.fasterxml.jackson.databind.JsonNode;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ImmunizationData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ImmunizationDataList;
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
public class ImmunizationEmrDataService extends AbstractEmrDataService implements EmrDataService {

    protected static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    public ImmunizationEmrDataService(EmrFhirProperties emrFhirProperties, RestTemplate restTemplate) {
        super(emrFhirProperties, restTemplate);
    }

    @Override
    public void processData(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        String fullUrl = emrFhirProperties.getServerBaseUrl()
                + emrFhirProperties.getImmunizationEndpoint()
                + "?" + emrFhirProperties.getPatientParameter() + "=" + patientSummaryResponse.getPatientId();
        log.info("Requesting immunization data from URL: {}", fullUrl);

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authorizationHeader);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(fullUrl, HttpMethod.GET, entity, String.class);

            ImmunizationDataList immunizationDataList = mapResponseToImmunizationDataList(response.getBody());
            patientSummaryResponse.setImmunizationData(immunizationDataList);

        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("HTTP error occurred: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
        } catch (RestClientException e) {
            log.error("Error occurred while making REST call: {}", e.getMessage());
        } catch (Exception e) {
            log.error("An unexpected error occurred: {}", e.getMessage());
        }
    }

    private ImmunizationDataList mapResponseToImmunizationDataList(String response) {
        ImmunizationDataList immunizationDataList = new ImmunizationDataList();
        List<ImmunizationData> immunizationDataEntries = new ArrayList<>();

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

                    immunizationDataEntries.add(immunizationData);
                }
            }

            immunizationDataList.setImmunizationDataList(immunizationDataEntries);
            immunizationDataList.setNote("");

        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return immunizationDataList;
    }

}
