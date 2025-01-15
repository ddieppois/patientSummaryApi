package com.phsa.phsalrasmartfhirpatientsummaryapi.controllers;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
public class BundleController {

    private final BundleGeneratorService bundleGeneratorService;

    @PostMapping("/bundle")
    public ResponseEntity<String> generateFhirBundle(@RequestBody PatientSummaryResponse summaryResponse) {

        if (summaryResponse == null) {
            log.error("Received null PatientSummaryResponse for FHIR bundle generation");
            return ResponseEntity.badRequest().build();
        }

        log.info("Received request to generate FHIR bundle for patientId: {}", summaryResponse.getPatientId());

        String fhirBundleJson = bundleGeneratorService.generateFhirBundle(summaryResponse);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return ResponseEntity.ok().headers(headers).body(fhirBundleJson);
    }

}
