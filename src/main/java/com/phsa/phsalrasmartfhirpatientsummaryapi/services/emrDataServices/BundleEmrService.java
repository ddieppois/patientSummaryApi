package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.rest.api.MethodOutcome;
import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.client.interceptor.LoggingInterceptor;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.Bundle;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class BundleEmrService {

    private final FhirContext fhirContext;

    public BundleEmrService(FhirContext fhirContext) {
        this.fhirContext = fhirContext;
    }

    /**
     * Sends a FHIR Bundle as a document to the specified FHIR server URL
     *
     * @param bundleJson        The JSON representation of the FHIR Bundle
     * @param bundleEndpointUrl The FHIR server URL to send the bundle to
     * @return The response from the FHIR server as a string
     */
    public String sendDocumentBundle(String bundleJson, String bundleEndpointUrl) {
        try {
            IGenericClient client = fhirContext.newRestfulGenericClient(bundleEndpointUrl);
            client.registerInterceptor(new LoggingInterceptor(true));

            // Parse the JSON bundle into a FHIR Bundle object
            Bundle bundle = fhirContext.newJsonParser().parseResource(Bundle.class, bundleJson);

            // Post the bundle directly to the server
            MethodOutcome outcome = client
                    .create()
                    .resource(bundle)
                    .encodedJson()
                    .execute();

            String createdResourceId = outcome.getId().toUnqualified().getValue();
            log.info("Bundle created at URL: {}", createdResourceId);

            return "Bundle created successfully at URL: " + createdResourceId;

        } catch (Exception e) {
            log.error("Error sending document bundle to specified URL: {}", e.getMessage(), e);
            throw new RuntimeException("Error sending document bundle to specified URL: " + e.getMessage(), e);
        }
    }
}
