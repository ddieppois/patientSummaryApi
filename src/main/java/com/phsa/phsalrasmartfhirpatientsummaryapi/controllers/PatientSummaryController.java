package com.phsa.phsalrasmartfhirpatientsummaryapi.controllers;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PDFFormatEnum;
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

    /**
     * Get patient summary data for a given patientId
     * @param patientId
     * @param authorizationHeader
     * @return
     */
    @GetMapping("/{patientId:[0-9]+}")
    public ResponseEntity<PatientSummaryResponse> getPatientData(@PathVariable String patientId,
                                                                 @RequestHeader("Authorization") String authorizationHeader) {
        log.info("Received request for patient summary data for patientId: {}", patientId);
        return ResponseEntity.ok(patientResponseProcessor.processPatientSummaryResponse(patientId, authorizationHeader));
    }

    /**
     * Generate a PDF for the given PatientSummaryResponse
     * @param summaryResponse
     * @param orientation
     * @return
     */
    @PostMapping("/generate-pdf")
    public ResponseEntity<byte[]> generatePatientSummaryPdf(@RequestBody PatientSummaryResponse summaryResponse,
                                                            @RequestParam("orientation") PDFFormatEnum orientation) {

        if (summaryResponse == null) {
            log.error("Received null PatientSummaryResponse");
            return ResponseEntity.badRequest().build();
        }

        log.info("Received request to generate PDF for patientId: {}", summaryResponse.getPatientId());

        byte[] pdfBytes = orientation == PDFFormatEnum.LANDSCAPE ? patientSummaryLandscapePdfGeneratorService.generatePdf(summaryResponse) :
                patientSummaryPortraitPdfGenerator.generatePdf(summaryResponse);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"PatientSummary_" + summaryResponse.getPatientId() + ".pdf\"");
        headers.setContentLength(pdfBytes.length);

        return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
    }

    /**
     * Generate a FHIR bundle for the given PatientSummaryResponse
     * @param summaryResponse
     * @param authorizationHeader
     * @return
     */
    @PostMapping("/generate-fhir-bundle")
    public ResponseEntity<String> generateFhirBundle(@RequestBody PatientSummaryResponse summaryResponse,
                                                     @RequestHeader("Authorization") String authorizationHeader) {

        if (summaryResponse == null) {
            log.error("Received null PatientSummaryResponse for FHIR bundle generation");
            return ResponseEntity.badRequest().build();
        }

        log.info("Received request to generate FHIR bundle for patientId: {}", summaryResponse.getPatientId());

        String fhirBundleJson = bundleGeneratorService.generateFhirBundle(summaryResponse, authorizationHeader);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return ResponseEntity.ok().headers(headers).body(fhirBundleJson);
    }
}
