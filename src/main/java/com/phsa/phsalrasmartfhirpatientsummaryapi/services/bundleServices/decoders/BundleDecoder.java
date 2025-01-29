package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.decoders;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import org.hl7.fhir.r4.model.Bundle;

public interface BundleDecoder {

    PatientSummaryResponse decodeBundle(Bundle bundle, PatientSummaryResponse response);
}
