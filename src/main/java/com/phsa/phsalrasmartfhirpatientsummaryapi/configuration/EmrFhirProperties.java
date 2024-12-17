package com.phsa.phsalrasmartfhirpatientsummaryapi.configuration;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@Getter
public class EmrFhirProperties {

    @Value("${emr.fhir.server.base.url}")
    private String serverBaseUrl;
    @Value("${emr.fhir.endpoint.patient}")
    private String patientEndpoint;
    @Value("${emr.fhir.endpoint.practitioner}")
    private String practitionerEndpoint;
    @Value("${emr.fhir.endpoint.allergyIntolerance}")
    private String allergyIntoleranceEndpoint;
    @Value("${emr.fhir.endpoint.procedure}")
    private String procedureEndpoint;
    @Value("${emr.fhir.endpoint.medicationStatement}")
    private String medicationStatementEndpoint;
    @Value("${emr.fhir.endpoint.condition}")
    private String conditionEndpoint;
    @Value("${emr.fhir.endpoint.immunization}")
    private String immunizationEndpoint;
    @Value("${emr.fhir.endpoint.organization}")
    private String organizationEndpoint;
    @Value("${emr.fhir.endpoint.observation}")
    private String observationEndpoint;
    @Value("${emr.fhir.patient.parameter}")
    private String patientParameter;

}
