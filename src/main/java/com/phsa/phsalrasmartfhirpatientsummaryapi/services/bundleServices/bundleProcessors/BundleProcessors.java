package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import org.hl7.fhir.r4.model.Bundle;

import java.util.List;

public interface BundleProcessors {
    List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader);
}
