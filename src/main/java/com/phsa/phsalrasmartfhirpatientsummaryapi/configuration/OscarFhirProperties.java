package com.phsa.phsalrasmartfhirpatientsummaryapi.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class OscarFhirProperties {

    @Value("${oscar.fhir.server.base.url}")
    private String serverBaseUrl;
    @Value("${oscar.fhir.endpoint.patient}")
    private String endpointPatient;
    @Value("${oscar.fhir.endpoint.practitioner}")
    private String endpointPractitioner;

    public String getServerBaseUrl() {
        return serverBaseUrl;
    }

    public String getEndpointPatient() {
        return endpointPatient;
    }

    public String getEndpointPractitioner() {
        return endpointPractitioner;
    }

}
