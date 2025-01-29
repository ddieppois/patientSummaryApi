package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices;

import ca.uhn.fhir.context.FhirContext;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.decoders.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.Bundle;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@Slf4j
@RequiredArgsConstructor
public class BundleDecoderService {

    private final FhirContext fhirContext;
    private final PatientBundleDecoder patientBundleDecoder;
    private final PractitionerBundleDecoder practitionerBundleDecoder;
    private final OrganizationBundleDecoder organizationBundleDecoder;
    private final AllergyIntoleranceBundleDecoder allergyIntoleranceBundleDecoder;
    private final ConditionBundleDecoder conditionBundleDecoder;
    private final ObservationBundleDecoder observationBundleDecoder;
    private final ProcedureBundleDecoder procedureBundleDecoder;
    private final MedicationStatementBundleDecoder medicationBundleDecoder;
    private final ImmunizationBundleDecoder immunizationBundleDecoder;
    private final CompositionBundleDecoder compositionBundleDecoder;
    private final RestTemplate restTemplate = new RestTemplate();

    /**
     * Decodes a FHIR Bundle from a URL into a fully populated PatientSummaryResponse.
     *
     * @param bundleUrl The FHIR server URL where the bundle is located.
     * @return A fully populated PatientSummaryResponse.
     */
    public PatientSummaryResponse decodeBundle(String bundleUrl) {
        log.info("Decoding FHIR Bundle from URL: {}", bundleUrl);

        // Fetch the bundle from the provided URL
        Bundle bundle = fetchBundleFromUrl(bundleUrl);

        // Initialize an empty PatientSummaryResponse
        PatientSummaryResponse patientSummaryResponse = new PatientSummaryResponse();

        // Process each section using the respective decoders
        patientSummaryResponse = compositionBundleDecoder.decodeBundle(bundle, patientSummaryResponse);
        patientSummaryResponse = patientBundleDecoder.decodeBundle(bundle, patientSummaryResponse);
        patientSummaryResponse = practitionerBundleDecoder.decodeBundle(bundle, patientSummaryResponse);
        patientSummaryResponse = organizationBundleDecoder.decodeBundle(bundle, patientSummaryResponse);
        patientSummaryResponse = allergyIntoleranceBundleDecoder.decodeBundle(bundle, patientSummaryResponse);
        patientSummaryResponse = conditionBundleDecoder.decodeBundle(bundle, patientSummaryResponse);
        patientSummaryResponse = observationBundleDecoder.decodeBundle(bundle, patientSummaryResponse);
        patientSummaryResponse = procedureBundleDecoder.decodeBundle(bundle, patientSummaryResponse);
        patientSummaryResponse = medicationBundleDecoder.decodeBundle(bundle, patientSummaryResponse);
        patientSummaryResponse = immunizationBundleDecoder.decodeBundle(bundle, patientSummaryResponse);

        log.info("Successfully decoded all FHIR resources for Patient ID: {}", patientSummaryResponse.getPatientId());

        return patientSummaryResponse;
    }

    /**
     * Fetch a FHIR Bundle from a given URL.
     *
     * @param bundleUrl URL to fetch the FHIR Bundle from.
     * @return A parsed FHIR Bundle.
     */
    private Bundle fetchBundleFromUrl(String bundleUrl) {
        try {
            log.info("Fetching FHIR Bundle from URL: {}", bundleUrl);

            // Make an HTTP GET request
            ResponseEntity<String> response = restTemplate.getForEntity(bundleUrl, String.class);

            // Check for non-200 responses
            if (response.getStatusCode() != HttpStatus.OK || response.getBody() == null) {
                throw new RuntimeException("Failed to retrieve bundle, HTTP Status: " + response.getStatusCode());
            }

            // Convert JSON string to Bundle using HAPI FHIR
            Bundle bundle = fhirContext.newJsonParser().parseResource(Bundle.class, response.getBody());

            log.info("Successfully fetched and parsed FHIR Bundle from {}", bundleUrl);
            return bundle;

        } catch (Exception e) {
            log.error("Error fetching Bundle from URL {}: {}", bundleUrl, e.getMessage(), e);
            throw new RuntimeException("Failed to retrieve Bundle from URL: " + bundleUrl, e);
        }
    }
}
