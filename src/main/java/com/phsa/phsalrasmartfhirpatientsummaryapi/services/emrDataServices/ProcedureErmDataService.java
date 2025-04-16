package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.fasterxml.jackson.databind.JsonNode;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.exceptions.InvalidEmrResourceRequestException;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ProcedureData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.context.PHSAContextTransform;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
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

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private final PHSAContextTransform contextTransform;

    public ProcedureErmDataService(
            EmrFhirProperties emrFhirProperties,
            RestTemplate restTemplate,
            PHSAContextTransform contextTransform
    ) {
        super(emrFhirProperties, restTemplate);
        this.contextTransform = contextTransform;
    }

    @Override
    public void processData(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        String fullUrl = emrFhirProperties.getServerBaseUrl()
                + emrFhirProperties.getProcedureEndpoint()
                + "?" + emrFhirProperties.getPatientParameter() + "=" + patientSummaryResponse.getPatientId();

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authorizationHeader);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(fullUrl, HttpMethod.GET, entity, String.class);
            String rawEmrBundle = response.getBody();

            String transformedBundleJson = contextTransform.transformData(rawEmrBundle, authorizationHeader);

            List<ProcedureData> procedureDataList = mapResponseToProcedureData(transformedBundleJson);
            patientSummaryResponse.setProcedureData(procedureDataList);

        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("HTTP error occurred while fetching or transforming EMR procedures: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new InvalidEmrResourceRequestException("EMR server returned error during procedure retrieval", e);
        } catch (RestClientException e) {
            log.error("REST client error during EMR procedure retrieval: {}", e.getMessage());
            throw new InvalidEmrResourceRequestException("REST client error during procedure retrieval", e);
        } catch (InvalidEmrResourceRequestException e) {
            log.error("Invalid EMR request during procedure processing: {}", e.getMessage(), e);
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error occurred while processing EMR procedure data", e);
            throw new InvalidEmrResourceRequestException("Unexpected error while processing EMR procedure data", e);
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

                    JsonNode codeNode = resource.path("code");
                    if (!codeNode.path("text").isMissingNode()) {
                        procedureData.setProcedure(codeNode.path("text").asText());
                    }

                    String performedDateTime = resource.path("performedDateTime").asText();
                    if (!performedDateTime.isEmpty()) {
                        procedureData.setDatePerformed(LocalDate.parse(performedDateTime, DATE_FORMATTER));
                    }

                    JsonNode noteArray = resource.path("note");
                    if (noteArray.isArray() && !noteArray.isEmpty()) {
                        procedureData.setNote(noteArray.get(0).path("text").asText());
                    }

                    procedureDataList.add(procedureData);
                }
            }

            return procedureDataList;

        } catch (Exception e) {
            throw new InvalidEmrResourceRequestException("Error parsing transformed procedure bundle", e);
        }
    }
}
