package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.fasterxml.jackson.databind.JsonNode;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.exceptions.InvalidEmrResourceRequestException;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ProblemData;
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
public class ProblemEmrDataService extends AbstractEmrDataService implements EmrDataService {

    protected static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    public ProblemEmrDataService(EmrFhirProperties emrFhirProperties, RestTemplate restTemplate) {
        super(emrFhirProperties, restTemplate);
    }

    @Override
    public void processData(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        String fullUrl = emrFhirProperties.getServerBaseUrl()
                + emrFhirProperties.getConditionEndpoint()
                + "?" + emrFhirProperties.getPatientParameter() + "=" + patientSummaryResponse.getPatientId();

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authorizationHeader);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(fullUrl, HttpMethod.GET, entity, String.class);
            List<ProblemData> problemDataList = mapResponseToProblemData(response.getBody());
            patientSummaryResponse.setProblemData(problemDataList);

        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("HTTP error occurred: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new InvalidEmrResourceRequestException("EMR server returned error", e);
        } catch (RestClientException e) {
            log.error("Error occurred while making REST call: {}", e.getMessage());
            throw new InvalidEmrResourceRequestException("REST client error", e);
        } catch (InvalidEmrResourceRequestException e) {
            log.error("Invalid EMR request: {}", e.getMessage(), e);
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error occurred while processing problem data", e);
            throw new InvalidEmrResourceRequestException("Unexpected error while processing problem data", e);
        }
    }

    private List<ProblemData> mapResponseToProblemData(String response) {
        List<ProblemData> problemDataList = new ArrayList<>();

        try {
            JsonNode rootNode = objectMapper.readTree(response);
            JsonNode entries = rootNode.path("entry");

            if (entries.isArray()) {
                for (JsonNode entry : entries) {
                    JsonNode resource = entry.path("resource");
                    ProblemData problemData = new ProblemData();
                    problemData.setConditionId(resource.path("id").asText());

                    // Map problem field
                    JsonNode codeNode = resource.path("code").path("coding");
                    if (codeNode.isArray() && !codeNode.isEmpty()) {
                        problemData.setProblem(codeNode.get(0).path("display").asText());
                    }

                    // Map onsetDate (using recordedDate)
                    String recordedDate = resource.path("recordedDate").asText();
                    if (!recordedDate.isEmpty()) {
                        problemData.setOnsetDate(LocalDate.parse(recordedDate, DATE_FORMATTER));
                    }

                    // Map active field (using clinicalStatus)
                    JsonNode clinicalStatusNode = resource.path("clinicalStatus").path("coding");
                    if (clinicalStatusNode.isArray() && !clinicalStatusNode.isEmpty()) {
                        String clinicalStatus = clinicalStatusNode.get(0).path("code").asText();
                        problemData.setActive("active".equalsIgnoreCase(clinicalStatus));
                    }

                    // Map notes (using note array)
                    JsonNode noteNode = resource.path("note");
                    if (noteNode.isArray() && !noteNode.isEmpty()) {
                        StringBuilder notesBuilder = new StringBuilder();
                        for (JsonNode note : noteNode) {
                            notesBuilder.append(note.path("text").asText()).append(" ");
                        }
                        problemData.setNote(notesBuilder.toString().trim());
                    }

                    problemDataList.add(problemData);
                }
            }

            return problemDataList;

        } catch (Exception e) {
            throw new InvalidEmrResourceRequestException("Error while mapping Condition data", e);
        }
    }
}
