package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.fasterxml.jackson.databind.JsonNode;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.MedicationData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.MedicationStatementData;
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
public class MedicationEmrDataService extends AbstractEmrDataService implements EmrDataService {

    protected static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    public MedicationEmrDataService(EmrFhirProperties emrFhirProperties, RestTemplate restTemplate) {
        super(emrFhirProperties, restTemplate);
    }

    @Override
    public void processData(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        String fullUrl = emrFhirProperties.getServerBaseUrl() + emrFhirProperties.getMedicationStatementEndpoint() + "?patient.id=" + patientSummaryResponse.getPatientId();
        log.info("Requesting medication data from URL: {}", fullUrl);

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authorizationHeader);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(fullUrl, HttpMethod.GET, entity, String.class);
            MedicationData medicationData = mapResponseToMedicationData(response.getBody());

            patientSummaryResponse.setMedicationData(medicationData);

        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("HTTP error occurred: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
        } catch (RestClientException e) {
            log.error("Error occurred while making REST call: {}", e.getMessage());
        } catch (Exception e) {
            log.error("An unexpected error occurred: {}", e.getMessage());
        }
    }

    private MedicationData mapResponseToMedicationData(String response) {
        MedicationData medicationData = new MedicationData();
        List<MedicationStatementData> medicationStatementList = new ArrayList<>();
        StringBuilder notesBuilder = new StringBuilder();

        try {
            JsonNode rootNode = objectMapper.readTree(response);
            JsonNode entries = rootNode.path("entry");

            if (entries.isArray()) {
                for (JsonNode entry : entries) {
                    JsonNode resource = entry.path("resource");
                    MedicationStatementData medicationStatementData = new MedicationStatementData();
                    medicationStatementData.setMedicationId(resource.path("id").asText());

                    // Map medication
                    medicationStatementData.setMedication(resource.path("medicationCodeableConcept").path("text").asText());

                    // Map dose if available
                    if (resource.path("dosage").isArray() && !resource.path("dosage").isEmpty()) {
                        medicationStatementData.setDose(resource.path("dosage").get(0).path("text").asText());
                    }

                    // Map start and end dates
                    String startDate = resource.path("effectivePeriod").path("start").asText();
                    String endDate = resource.path("effectivePeriod").path("end").asText();
                    if (!startDate.isEmpty()) {
                        medicationStatementData.setStartDate(LocalDate.parse(startDate, DATE_FORMATTER));
                    }
                    if (!endDate.isEmpty()) {
                        medicationStatementData.setEndDate(LocalDate.parse(endDate, DATE_FORMATTER));
                    }

                    // Collect notes
                    if (resource.path("note").isArray() && !resource.path("note").isEmpty()) {
                        String note = resource.path("note").get(0).path("text").asText();
                        notesBuilder.append(note).append("\n");
                    }

                    medicationStatementList.add(medicationStatementData);
                }
            }

            // Set notes and medication statements
            medicationData.setMedicationStatementList(medicationStatementList);
            medicationData.setNote(notesBuilder.toString().trim());

        } catch (Exception e) {
            throw new RuntimeException("Failed to map response to MedicationData", e);
        }

        return medicationData;
    }
}
