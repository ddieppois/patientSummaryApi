package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.fasterxml.jackson.databind.JsonNode;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.exceptions.InvalidEmrResourceRequestException;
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

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authorizationHeader);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(fullUrl, HttpMethod.GET, entity, String.class);
            ImmunizationDataList immunizationDataList = mapResponseToImmunizationDataList(response.getBody());
            patientSummaryResponse.setImmunizationData(immunizationDataList);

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
            log.error("Unexpected error occurred while processing immunization data", e);
            throw new InvalidEmrResourceRequestException("Unexpected error while processing immunization data", e);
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

                    // Immunization ID
                    immunizationData.setImmunizationId(resource.path("id").asText());

                    // Agent (prefer preventionName from extensions, fallback to vaccineCode.text)
                    String agent = null;
                    JsonNode extensions = resource.path("extension");
                    if (extensions.isArray()) {
                        for (JsonNode ext : extensions) {
                            if ("preventionName".equals(ext.path("url").asText())) {
                                agent = ext.path("valueString").asText();
                                break;
                            }
                        }
                    }

                    // Fallback if preventionName not found
                    if (agent == null || agent.isBlank()) {
                        agent = resource.path("vaccineCode").path("text").asText();
                    }

                    immunizationData.setAgent(agent);

                    // Date administered
                    String occurrenceDate = resource.path("occurrenceDateTime").asText();
                    if (!occurrenceDate.isEmpty()) {
                        immunizationData.setDateAdministered(LocalDate.parse(occurrenceDate.substring(0, 10), DATE_FORMATTER));
                    }

                    immunizationDataEntries.add(immunizationData);
                }
            }

            immunizationDataList.setImmunizationDataList(immunizationDataEntries);

        } catch (Exception e) {
            log.error("Failed to parse immunization data from response", e);
            throw new InvalidEmrResourceRequestException("Failed to map immunization data", e);
        }

        return immunizationDataList;
    }
}
