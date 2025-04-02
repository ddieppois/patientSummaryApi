package com.phsa.phsalrasmartfhirpatientsummaryapi.controllers;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phsa.phsalrasmartfhirpatientsummaryapi.exceptions.InvalidEmrResourceRequestException;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PDFFormatEnum;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ImmunizationData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.PHSAPatient;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.OscarPSResponseProcessor;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.phsa.ImmunizationPhsaDataService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.phsa.PatientPhsaEmrDataService;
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
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/patient")
@RequiredArgsConstructor
@Slf4j
public class PatientSummaryController {

    private final OscarPSResponseProcessor oscarPSResponseProcessor;
    private final ImmunizationPhsaDataService immunizationPhsaDataService;
    private final PatientPhsaEmrDataService patientPhsaEmrDataService;
    private final PatientSummaryPortraitPdfGeneratorService patientSummaryPortraitPdfGenerator;
    private final PatientSummaryLandscapePdfGeneratorService patientSummaryLandscapePdfGeneratorService;

    @GetMapping
    public ResponseEntity<PatientSummaryResponse> getPatientData(
            @RequestHeader("Authorization") String authorizationHeader) {

        // Remove "Bearer " prefix if present
        String token = authorizationHeader.startsWith("Bearer ")
                ? authorizationHeader.substring(7)
                : authorizationHeader;

        // Decode the token payload and extract IDs
        Map<String, Object> tokenPayload = decodeTokenPayload(token);
        String patientId = Optional.ofNullable(tokenPayload)
                .map(payload -> (Map<String, Object>) payload.get("context"))
                .map(context -> (String) context.get("patient"))
                .orElse("");

        String practitionerId = Optional.ofNullable(tokenPayload)
                .map(payload -> (Map<String, Object>) payload.get("context"))
                .map(context -> (String) context.get("practitioner"))
                .orElse("");

        if (!StringUtils.hasText(patientId)) {
            log.warn("Missing patient ID in token context");
            return ResponseEntity.badRequest().build();
        }

        log.info("Processing patient({}) summary data from practitioner({})", patientId, practitionerId);

        PatientSummaryResponse response = oscarPSResponseProcessor.processPatientSummaryResponse(patientId, authorizationHeader);

        if (!StringUtils.hasText(response.getContextLaunchCode())) {
            throw new InvalidEmrResourceRequestException("ContextLaunchCode is missing for patient(" + patientId + ")");
        }

        return ResponseEntity.ok(response);

    }

    private Map<String, Object> decodeTokenPayload(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length < 2) {
                throw new IllegalArgumentException("Invalid JWT token format");
            }
            String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]));
            ObjectMapper mapper = new ObjectMapper();
            return mapper.readValue(payloadJson, new TypeReference<Map<String, Object>>() {
            });
        } catch (Exception e) {
            throw new RuntimeException("Failed to decode token", e);
        }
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
     * Get patient demographic data (last name and date of birth) for the given patient PHN
     */
    @GetMapping("/{patientPhn:[0-9]+}/phsa/demographics")
    public ResponseEntity<PHSAPatient> getPhsaPatientDemographics(@PathVariable String patientPhn,
                                                                  @RequestHeader("Authorization") String authorizationHeader) {
        log.info("Received request for PHSA Patient Demographics for patientPHN: {}", patientPhn);
        PHSAPatient patient = patientPhsaEmrDataService.retrievePatientData(patientPhn, authorizationHeader);
        if (patient == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        return ResponseEntity.ok(patient);
    }

}
