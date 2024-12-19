package com.phsa.phsalrasmartfhirpatientsummaryapi.controllers;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PDFFormatEnum;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ImmunizationData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.OscarPSResponseProcessor;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleGeneratorService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.phsa.ImmunizationPhsaDataService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.fhir.bundleServices.FHIRBundleGeneratorService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGeneratorServices.PatientSummaryLandscapePdfGeneratorService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGeneratorServices.PatientSummaryPortraitPdfGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

@RestController
@RequestMapping("/api/patient")
@RequiredArgsConstructor
@Slf4j
public class PatientSummaryController {

    private final OscarPSResponseProcessor oscarPSResponseProcessor;
    private final ImmunizationPhsaDataService immunizationPhsaDataService;
    private final PatientSummaryPortraitPdfGeneratorService patientSummaryPortraitPdfGenerator;
    private final PatientSummaryLandscapePdfGeneratorService patientSummaryLandscapePdfGeneratorService;
    private final BundleGeneratorService bundleGeneratorService;
    private final FHIRBundleGeneratorService fhirBundleGeneratorService;

    /**
     * Get patient summary data for the given patientId
     *
     * @param patientId
     * @param authorizationHeader
     * @return
     */
    @GetMapping("/{patientId:[0-9]+}")
    public ResponseEntity<PatientSummaryResponse> getPatientData(@PathVariable String patientId,
                                                                 @RequestHeader("Authorization") String authorizationHeader) {
        log.info("Received request for patient summary data for patientId: {}", patientId);
        return ResponseEntity.ok(oscarPSResponseProcessor.processPatientSummaryResponse(patientId, authorizationHeader));
    }

    /**
     * Return a static test PatientSummaryResponse JSON.
     *
     * @return ResponseEntity<String>
     */
    @GetMapping("/test-summary")
    public ResponseEntity<String> getTestPatientSummary() {
        try {
            log.info("Returning static test PatientSummaryResponse");

            // Load the static JSON file as a stream
            Resource resource = new ClassPathResource("static/PatientSummaryResponseExample.json");
            InputStream inputStream = resource.getInputStream();
            String jsonContent = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(jsonContent);

        } catch (IOException e) {
            log.error("Error loading test PatientSummaryResponse JSON file", e);

            // Include the detailed error message in the response
            String errorMessage = String.format(
                    "{\"error\": \"Unable to load test data\", \"details\": \"%s\"}",
                    e.getMessage()
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorMessage);
        }
    }


    /**
     * Get immunization data for the given patient PHN
     *
     * @param patientPhn
     * @param authorizationHeader
     * @return
     */
    @GetMapping("/{patientPhn:[0-9]+}/phsa")
    public ResponseEntity<List<ImmunizationData>> getPhsaImmunizationData(@PathVariable String patientPhn,
                                                                          @RequestHeader("Authorization") String authorizationHeader) {
        log.info("Received request for Immunization data for patientPHN: {}", patientPhn);
        return ResponseEntity.ok(immunizationPhsaDataService.retrieveImmunizationData(patientPhn, authorizationHeader));
    }

    /**
     * Generate a PDF for the given PatientSummaryResponse
     *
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
     *
     * @param summaryResponse
     * @param authorizationHeader
     * @return
     */
    @PostMapping("/generate-fhir-bundle")
    public ResponseEntity<String> generateFhirBundle(@RequestBody PatientSummaryResponse summaryResponse,
                                                     @RequestHeader("Authorization") String authorizationHeader,
                                                     @RequestHeader("PHSA-Authorization") String phsaAuthorizationHeader) {

        if (summaryResponse == null) {
            log.error("Received null PatientSummaryResponse for FHIR bundle generation");
            return ResponseEntity.badRequest().build();
        }

        log.info("Received request to generate FHIR bundle for patientId: {}", summaryResponse.getPatientId());

        String fhirBundleJson = bundleGeneratorService.generateFhirBundle(summaryResponse, authorizationHeader, phsaAuthorizationHeader);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return ResponseEntity.ok().headers(headers).body(fhirBundleJson);
    }


    /**
     * Generate a FHIR bundle for the given patientId
     *
     * @param patientId
     * @return
     */
    @GetMapping("/generate-local-fhir-bundle")
    public ResponseEntity<String> generateLocalFhirBundle(@RequestParam String patientId) {

        log.info("Received request to generate local FHIR bundle for patientId: {}", patientId);

        String fhirBundleJson = fhirBundleGeneratorService.generateFhirBundle(patientId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return ResponseEntity.ok().headers(headers).body(fhirBundleJson);
    }
}
