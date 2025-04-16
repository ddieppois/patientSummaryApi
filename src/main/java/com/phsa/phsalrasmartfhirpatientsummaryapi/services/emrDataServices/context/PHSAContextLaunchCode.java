package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.context;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;
import com.phsa.phsalrasmartfhirpatientsummaryapi.exceptions.InvalidEmrResourceRequestException;
import lombok.RequiredArgsConstructor;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.conn.ssl.NoopHostnameVerifier;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.hl7.fhir.r4.model.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PHSAContextLaunchCode {

    @Value("${phsa.fhir.endpoint.context}")
    private String contextEndpoint;

    private final FhirContext fhirContext;

    /**
     * Retrieves the launch code by posting a FHIR Parameters resource to the set-context operation.
     *
     * @param patient            the Patient resource to use as context
     * @param authorizationToken the EMR access token
     * @return the launchID value from the response
     */
    public String retrieveContextLaunchCode(Patient patient, String authorizationToken) {
        try {
            fixBCPhnIfRequired(patient);
            IParser jsonParser = fhirContext.newJsonParser().setPrettyPrint(true);
            Parameters params = createContextParameters(patient);
            String requestBody = jsonParser.encodeResourceToString(params);

            HttpPost httpPost = new HttpPost(contextEndpoint + "/$set-context");
            httpPost.setHeader("Content-Type", "application/json");
            httpPost.setHeader("Authorization", "Bearer " + authorizationToken);
            httpPost.setEntity(new StringEntity(requestBody));

            try (CloseableHttpClient httpClient = HttpClients.custom()
                    .setSSLHostnameVerifier(new NoopHostnameVerifier())
                    .build();
                 CloseableHttpResponse response = httpClient.execute(httpPost)) {

                int statusCode = response.getStatusLine().getStatusCode();
                String responseString = EntityUtils.toString(response.getEntity());

                Parameters responseParams = (Parameters) jsonParser.parseResource(responseString);

                if (statusCode == 200) {
                    String launchId = null;
                    for (Parameters.ParametersParameterComponent parameter : responseParams.getParameter()) {
                        if ("launchID".equals(parameter.getName()) && parameter.getValue() instanceof StringType) {
                            launchId = ((StringType) parameter.getValue()).getValue();
                        }
                    }
                    if (launchId == null) {
                        throw new InvalidEmrResourceRequestException("Context response received without launchID.");
                    }
                    return launchId;

                } else if (statusCode == 400) {
                    String diagnostics = extractDiagnosticsFromOutcome(responseParams);
                    throw new InvalidEmrResourceRequestException("Context request failed: " + diagnostics);
                } else {
                    throw new InvalidEmrResourceRequestException("Unexpected HTTP error: " + statusCode + ". Response: " + responseString);
                }

            }

        } catch (IOException e) {
            throw new InvalidEmrResourceRequestException("IO error occurred during context launch code retrieval", e);
        } catch (Exception e) {
            throw new InvalidEmrResourceRequestException("Unexpected error while retrieving context launch code", e);
        }
    }

    private String extractDiagnosticsFromOutcome(Parameters responseParams) {
        for (Parameters.ParametersParameterComponent parameter : responseParams.getParameter()) {
            if ("outcome".equals(parameter.getName()) && parameter.getResource() instanceof OperationOutcome outcome) {
                return outcome.getIssue().stream()
                        .filter(issue -> issue.hasDiagnostics())
                        .map(OperationOutcome.OperationOutcomeIssueComponent::getDiagnostics)
                        .findFirst()
                        .orElse("Context failed without diagnostics.");
            }
        }
        return "Context outcome not found in response.";
    }


    private void fixBCPhnIfRequired(Patient patient) {
        for (Identifier id : patient.getIdentifier()) {
            if (id.getSystem() != null && id.getSystem().equalsIgnoreCase("https://fhir.infoway-inforoute.ca/NamingSystem/ca-bc-patient-healthcare-id")) {
                if (id.getValue() != null && id.getValue().endsWith(":")) {
                    id.setValue(id.getValue().replace(':', ' ').trim());
                }
            }
        }

    }

    /**
     * Helper method to create the Parameters resource used for the set-context operation.
     *
     * @param patient the Patient resource to include in the context
     * @return a Parameters resource populated with the required context parameters
     */
    private Parameters createContextParameters(Patient patient) {
        Parameters params = new Parameters();
        params.setId(UUID.randomUUID().toString());

        // Set meta with the set-context input parameters profile
        Meta meta = new Meta();
        List<CanonicalType> profiles = new ArrayList<>();
        profiles.add(new CanonicalType("http://fhir.infoway-inforoute.ca/io/HALO/StructureDefinition/set-context-input-parameters"));
        meta.setProfile(profiles);
        params.setMeta(meta);

        // Create a patient reference using a generated UUID
        String patientReferenceUuid = "urn:uuid:" + UUID.randomUUID().toString();
        Reference patientReference = new Reference();
        patientReference.setReference(patientReferenceUuid);
        patientReference.setType("Patient");

        // Add the patient parameter
        params.addParameter().setName("patient").setValue(patientReference);

        // Create a Bundle resource to hold the patient resource
        Bundle bundle = new Bundle();
        bundle.setId(UUID.randomUUID().toString());
        bundle.setType(Bundle.BundleType.TRANSACTION);

        // Set meta with the transaction bundle profile
        Meta bundleMeta = new Meta();
        List<CanonicalType> bundleProfiles = new ArrayList<>();
        bundleProfiles.add(new CanonicalType("http://fhir.infoway-inforoute.ca/io/HALO/StructureDefinition/set-context-transaction-bundle"));
        bundleMeta.setProfile(bundleProfiles);
        bundle.setMeta(bundleMeta);

        // Create an entry with the patient resource
        Bundle.BundleEntryComponent entry = new Bundle.BundleEntryComponent();
        Bundle.BundleEntryRequestComponent requestComponent = new Bundle.BundleEntryRequestComponent();
        requestComponent.setMethod(Bundle.HTTPVerb.POST);
        requestComponent.setUrl("Patient");
        entry.setRequest(requestComponent);
        entry.setFullUrl(patientReferenceUuid);
        entry.setResource(patient);
        bundle.addEntry(entry);

        // Add the resources parameter with the bundle
        params.addParameter().setName("resources").setResource(bundle);

        return params;
    }
}
