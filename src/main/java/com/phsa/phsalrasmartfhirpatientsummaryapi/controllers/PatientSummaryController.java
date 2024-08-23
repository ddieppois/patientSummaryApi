package com.phsa.phsalrasmartfhirpatientsummaryapi.controllers;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.oscarModels.PatientDemographicData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.PatientResponseProcessor;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.oscarServices.PatientOscarDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/patient")
@RequiredArgsConstructor
public class PatientSummaryController {

    private final PatientResponseProcessor patientResponseProcessor;

    @GetMapping("/{patientId:[0-9]+}")
    public ResponseEntity<PatientSummaryResponse> getPatientData(@PathVariable String patientId,
                                                                 @RequestHeader("Authorization") String authorizationHeader) {
        return ResponseEntity.ok(patientResponseProcessor.processPatientSummaryResponse(patientId, authorizationHeader));
    }
}
