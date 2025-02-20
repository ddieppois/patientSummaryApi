package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class BundlePostService {

    @Value("${phsa.fhir.endpoint.communicationRequest}")
    private String communicationRequestEndpoint;

    public String postCommunicationRequest(String communicationRequest, String token) {
        // Placeholder for posting CommunicationRequest to EMR
        return communicationRequestEndpoint;
    }

}
