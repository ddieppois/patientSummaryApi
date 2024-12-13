package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.fasterxml.jackson.databind.JsonNode;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ProcedureData;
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
public class ProcedureErmDataService extends AbstractEmrDataService implements EmrDataService {

    protected static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    public ProcedureErmDataService(EmrFhirProperties emrFhirProperties, RestTemplate restTemplate) {
        super(emrFhirProperties, restTemplate);
    }

    @Override
    public void processData(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        String fullUrl = emrFhirProperties.getServerBaseUrl()
                + emrFhirProperties.getProcedureEndpoint()
                + "?" + emrFhirProperties.getPatientParameter() + "=" + patientSummaryResponse.getPatientId();
        log.info("Requesting procedures data from URL: {}", fullUrl);

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authorizationHeader);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(fullUrl, HttpMethod.GET, entity, String.class);
            List<ProcedureData> procedureDataList = mapResponseToProcedureData(response.getBody());

            patientSummaryResponse.setProcedureData(procedureDataList);

        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("HTTP error occurred: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
        } catch (RestClientException e) {
            log.error("Error occurred while making REST call: {}", e.getMessage());
        } catch (Exception e) {
            log.error("An unexpected error occurred: {}", e.getMessage());
        }
    }

    private List<ProcedureData> mapResponseToProcedureData(String response) {
        List<ProcedureData> procedureDataList = new ArrayList<>();

        try {
            JsonNode rootNode = objectMapper.readTree(response);
            JsonNode entries = rootNode.path("entry");

            if (entries.isArray()) {
                for (JsonNode entry : entries) {
                    JsonNode resource = entry.path("resource");
                    ProcedureData procedureData = new ProcedureData();
                    procedureData.setProcedureId(resource.path("id").asText());

                    // Map procedure code or category to `procedure`
                    JsonNode codeNode = resource.path("code");
                    if (!codeNode.path("text").isMissingNode()) {
                        procedureData.setProcedure(codeNode.path("text").asText());
                    } else if (!resource.path("category").path("text").isMissingNode()) {
                        procedureData.setProcedure(resource.path("category").path("text").asText());
                    }

                    // Map performedDateTime to `datePerformed`
                    String performedDateTime = resource.path("performedDateTime").asText();
                    if (!performedDateTime.isEmpty()) {
                        procedureData.setDatePerformed(LocalDate.parse(performedDateTime, DATE_FORMATTER));
                    }

                    // Map note
                    JsonNode noteArray = resource.path("note");
                    if (noteArray.isArray() && !noteArray.isEmpty()) {
                        procedureData.setNote(noteArray.get(0).path("text").asText());
                    }

                    procedureDataList.add(procedureData);
                }
            }

            return procedureDataList;

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
