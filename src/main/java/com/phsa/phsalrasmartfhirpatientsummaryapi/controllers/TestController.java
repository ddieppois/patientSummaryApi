package com.phsa.phsalrasmartfhirpatientsummaryapi.controllers;

import ca.uhn.fhir.context.FhirContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.context.PHSAContextLaunchCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.Patient;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@RestController
@RequestMapping("/test")
@RequiredArgsConstructor
@Slf4j
public class TestController {

    private final PHSAContextLaunchCode phsaContextLaunchCode;
    private final EmrFhirProperties emrFhirProperties;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final FhirContext fhirContext;

    @RequestMapping("/health")
    public String healthCheck() {
        return "Application is running!";
    }

    @RequestMapping("/context")
    public ResponseEntity<String> getContextLaunchCode(
            @RequestParam String patientId,
            @RequestParam String authorizationToken) {
        String fullUrl = emrFhirProperties.getServerBaseUrl()
                + emrFhirProperties.getPatientEndpoint() + "/" + patientId;

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + authorizationToken);
        HttpEntity<String> entity = new HttpEntity<>(headers);
        try {
            ResponseEntity<String> response = restTemplate.exchange(fullUrl, HttpMethod.GET, entity, String.class);
            String patientJson = response.getBody();
            // Convert the JSON into a FHIR Patient resource using HAPI FHIR parser
            Patient patient = fhirContext.newJsonParser().parseResource(Patient.class, patientJson);

            // Call the context service to retrieve the launch code
            String launchCode = phsaContextLaunchCode.retrieveContextLaunchCode(patient, authorizationToken);
            return ResponseEntity.ok("Launch code: " + launchCode);
        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("HTTP error occurred: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            return ResponseEntity.status(e.getStatusCode()).body("HTTP error: " + e.getResponseBodyAsString());
        } catch (RestClientException e) {
            log.error("Error occurred while making REST call: {}", e.getMessage());
            return ResponseEntity.status(500).body("REST error: " + e.getMessage());
        } catch (Exception e) {
            log.error("An unexpected error occurred: {}", e.getMessage());
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }
}
