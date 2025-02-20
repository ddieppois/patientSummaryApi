package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.phsa;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.PHSAPatient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Service
@Slf4j
public class PatientPhsaEmrDataService {

    @Value("${phsa.fhir.server.base.url}")
    private String serverBaseUrl;

    @Value("${emr.fhir.endpoint.patient}")
    private String patientEndpoint;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public PatientPhsaEmrDataService(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    public PHSAPatient retrievePatientData(String phn, String authorizationHeader) {
        String fullUrl = serverBaseUrl + patientEndpoint + "?identifier=https://fhir.infoway-inforoute.ca/NamingSystem/ca-bc-patient-healthcare-id|" + phn;
        log.info("Requesting patient data from URL: {}", fullUrl);

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authorizationHeader);
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(fullUrl, HttpMethod.GET, entity, String.class);

            return mapResponseToPHSAPatient(response.getBody());

        } catch (RestClientException e) {
            log.error("Error occurred while making REST call: {}", e.getMessage());
        } catch (Exception e) {
            log.error("An unexpected error occurred: {}", e.getMessage());
        }
        return null;
    }

    private PHSAPatient mapResponseToPHSAPatient(String response) {
        try {
            JsonNode rootNode = objectMapper.readTree(response);
            JsonNode entries = rootNode.path("entry");

            if (entries.isArray() && !entries.isEmpty()) {
                for (JsonNode entry : entries) {
                    JsonNode resource = entry.path("resource");
                    if ("Patient".equals(resource.path("resourceType").asText())) {
                        PHSAPatient patient = new PHSAPatient();
                        patient.setPhn(resource.path("id").asText());
                        patient.setLastName(resource.path("name").get(0).path("family").asText());
                        patient.setDob(resource.path("birthDate").asText());
                        return patient;
                    }
                }
            }
        } catch (Exception e) {
            log.error("An error occurred while mapping response to PHSAPatient: {}", e.getMessage());
            throw new RuntimeException("Failed to map response to PHSAPatient", e);
        }
        return null;
    }
}
