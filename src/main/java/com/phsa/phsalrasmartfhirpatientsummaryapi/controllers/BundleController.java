package com.phsa.phsalrasmartfhirpatientsummaryapi.controllers;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.BundleTypeEnum;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PDFFormatEnum;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleGeneratorService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.BundleEmrService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
public class BundleController {

    private final BundleGeneratorService bundleGeneratorService;
    private final BundleEmrService bundleEmrService;

    @PostMapping("/bundle")
    public ResponseEntity<String> generateFhirBundle(@RequestBody PatientSummaryResponse summaryResponse,
                                                     @RequestParam("type") BundleTypeEnum type) {

        if (summaryResponse == null) {
            log.error("Received null PatientSummaryResponse for FHIR bundle generation");
            return ResponseEntity.badRequest().build();
        }

        log.info("Received request to generate FHIR bundle for patientId: {}", summaryResponse.getPatientId());

        String fhirBundleJson = bundleGeneratorService.generateFhirBundle(summaryResponse, type);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return ResponseEntity.ok().headers(headers).body(fhirBundleJson);
    }

    /**
     * Endpoint to send a FHIR Bundle to a specific FHIR server URL
     *
     * @param bundleJson        The JSON representation of the FHIR Bundle
     * @param bundleEndpointUrl The FHIR server URL to send the bundle to
     * @return ResponseEntity containing the response from the FHIR server or an error message
     */
    @PostMapping("/send-bundle")
    public ResponseEntity<Map<String, String>> sendBundle(@RequestBody String bundleJson,
                                                          @RequestParam("url") String bundleEndpointUrl) {
        Map<String, String> response = new HashMap<>();
        try {
            log.info("Received request to send FHIR Bundle to URL: {}", bundleEndpointUrl);
            String result = bundleEmrService.sendDocumentBundle(bundleJson, bundleEndpointUrl);
            response.put("message", result);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error sending FHIR Bundle to URL: {}", bundleEndpointUrl, e);
            response.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }


}
