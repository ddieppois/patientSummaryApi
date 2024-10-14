package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import org.springframework.web.client.RestTemplate;

import java.time.format.DateTimeFormatter;

public class AbstractEmrDataService {
    protected final EmrFhirProperties emrFhirProperties;
    protected final RestTemplate restTemplate;
    protected final ObjectMapper objectMapper;
    protected static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_DATE;

    public AbstractEmrDataService(EmrFhirProperties emrFhirProperties, RestTemplate restTemplate) {
        this.emrFhirProperties = emrFhirProperties;
        this.restTemplate = restTemplate;
        this.objectMapper = new ObjectMapper();
    }
}
