package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.context;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phsa.phsalrasmartfhirpatientsummaryapi.exceptions.InvalidEmrResourceRequestException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.conn.ssl.NoopHostnameVerifier;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.hl7.fhir.r4.model.Bundle;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Slf4j
@Service
@RequiredArgsConstructor
public class PHSAContextTransform {

    @Value("${phsa.fhir.endpoint.context}")
    private String contextEndpoint;

    private final FhirContext fhirContext;
    private final ObjectMapper objectMapper;

    public String transformData(String emrData, String authorizationToken) {
        String url = contextEndpoint + "/$transformEmrData";

        try (CloseableHttpClient client = HttpClients.custom()
                .setSSLHostnameVerifier(NoopHostnameVerifier.INSTANCE)
                .build()) {

            HttpPost httpPost = new HttpPost(url);
            httpPost.setHeader("Content-Type", "application/fhir+json");
            httpPost.setHeader("Authorization", authorizationToken);
            httpPost.setEntity(new StringEntity(emrData, StandardCharsets.UTF_8));

            try (CloseableHttpResponse response = client.execute(httpPost)) {
                int statusCode = response.getStatusLine().getStatusCode();
                String responseBody = EntityUtils.toString(response.getEntity());

                if (statusCode >= 200 && statusCode < 300) {
                    return responseBody;
                } else {
                    log.error("Context transformation failed with status: {} - Response: {}", statusCode, responseBody);
                    throw new InvalidEmrResourceRequestException("Transformation failed with status: " + statusCode);
                }
            }

        } catch (IOException e) {
            log.error("IOException occurred during EMR data transformation: {}", e.getMessage());
            throw new InvalidEmrResourceRequestException("Transformation failed due to IO issue", e);
        }
    }

}