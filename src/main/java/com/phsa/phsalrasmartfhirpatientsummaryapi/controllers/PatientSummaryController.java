package com.phsa.phsalrasmartfhirpatientsummaryapi.controllers;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PDFFormat;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.PatientResponseProcessor;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGeneratorServices.PatientSummaryLandscapePdfGeneratorService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGeneratorServices.PatientSummaryPortraitPdfGeneratorService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleGeneratorService; // Make sure this service exists
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/patient")
@RequiredArgsConstructor
@Slf4j
public class PatientSummaryController {

    private final PatientResponseProcessor patientResponseProcessor;
    private final PatientSummaryPortraitPdfGeneratorService patientSummaryPortraitPdfGenerator;
    private final PatientSummaryLandscapePdfGeneratorService patientSummaryLandscapePdfGeneratorService;
    private final BundleGeneratorService bundleGeneratorService;

    @GetMapping("/{patientId:[0-9]+}")
    public ResponseEntity<PatientSummaryResponse> getPatientData(@PathVariable String patientId,
                                                                 @RequestHeader("Authorization") String authorizationHeader) {
        return ResponseEntity.ok(patientResponseProcessor.processPatientSummaryResponse(patientId, authorizationHeader));
    }

    @PostMapping("/generate-pdf")
    public ResponseEntity<byte[]> generatePatientSummaryPdf(@RequestBody PatientSummaryResponse summaryResponse,
                                                            @RequestParam("orientation") PDFFormat orientation) {
        if (summaryResponse == null) {
            log.error("Received null PatientSummaryResponse");
            return ResponseEntity.badRequest().build();
        }

        log.info("Received PatientSummaryResponse: {}", summaryResponse);

        byte[] pdfBytes = orientation == PDFFormat.LANDSCAPE ? patientSummaryLandscapePdfGeneratorService.generatePdf(summaryResponse) :
                patientSummaryPortraitPdfGenerator.generatePdf(summaryResponse);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"PatientSummary_" + summaryResponse.getPatientId() + ".pdf\"");
        headers.setContentLength(pdfBytes.length);

        return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
    }

    @PostMapping("/generate-fhir-bundle")
    public ResponseEntity<String> generateFhirBundle(@RequestBody PatientSummaryResponse summaryResponse,
                                                     @RequestHeader("Authorization") String authorizationHeader) {
        if (summaryResponse == null) {
            log.error("Received null PatientSummaryResponse for FHIR bundle generation");
            return ResponseEntity.badRequest().build();
        }

        String fhirBundleJson = bundleGeneratorService.generateFhirBundle(summaryResponse, authorizationHeader);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return ResponseEntity.ok().headers(headers).body(fhirBundleJson);
    }
}
