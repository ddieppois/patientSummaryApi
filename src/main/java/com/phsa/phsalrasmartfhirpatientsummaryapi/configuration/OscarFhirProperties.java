package com.phsa.phsalrasmartfhirpatientsummaryapi.configuration;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@Getter
public class OscarFhirProperties {

    @Value("${oscar.fhir.server.base.url}")
    private String serverBaseUrl;
    @Value("${oscar.fhir.endpoint.patient}")
    private String patientEndpoint;
    @Value("${oscar.fhir.endpoint.practitioner}")
    private String practitionerEndpoint;
    @Value("${oscar.fhir.endpoint.allergyIntolerance}")
    private String allergyIntoleranceEndpoint;
    @Value("${oscar.fhir.endpoint.procedure}")
    private String procedureEndpoint;

}
