package com.phsa.phsalrasmartfhirpatientsummaryapi.controllers;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.PatientResponseProcessor;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGenerator.PatientSummaryPdfGeneratorService;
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

    private final PatientSummaryPdfGeneratorService patientSummaryPdfGenerator;


    @GetMapping("/{patientId:[0-9]+}")
    public ResponseEntity<PatientSummaryResponse> getPatientData(@PathVariable String patientId,
                                                                 @RequestHeader("Authorization") String authorizationHeader) {
        return ResponseEntity.ok(patientResponseProcessor.processPatientSummaryResponse(patientId, authorizationHeader));
    }

    @PostMapping("/generate-pdf")
    public ResponseEntity<byte[]> generatePatientSummaryPdf(@RequestBody PatientSummaryResponse summaryResponse) {
        if (summaryResponse == null) {
            log.error("Received null PatientSummaryResponse");
            return ResponseEntity.badRequest().build();
        }

        log.info("Received PatientSummaryResponse: {}", summaryResponse);

        byte[] pdfBytes = patientSummaryPdfGenerator.generatePatientSummaryPdf(summaryResponse);

        // Prepare the response headers
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", "PatientSummary_" + summaryResponse.getPatientId() + ".pdf");
        headers.setContentLength(pdfBytes.length);

        // Return the PDF as a response entity
        return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
    }

}
