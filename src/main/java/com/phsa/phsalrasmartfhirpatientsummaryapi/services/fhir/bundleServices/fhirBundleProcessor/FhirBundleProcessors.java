package com.phsa.phsalrasmartfhirpatientsummaryapi.services.fhir.bundleServices.fhirBundleProcessor;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import org.hl7.fhir.r4.model.Bundle;

import java.util.List;

public interface FhirBundleProcessors {
    List<Bundle.BundleEntryComponent> processBundleResource(String resourceId);
}
