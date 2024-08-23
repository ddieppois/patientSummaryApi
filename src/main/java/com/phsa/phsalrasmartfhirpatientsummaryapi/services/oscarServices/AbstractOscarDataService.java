package com.phsa.phsalrasmartfhirpatientsummaryapi.services.oscarServices;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.OscarFhirProperties;
import org.springframework.web.client.RestTemplate;

import java.time.format.DateTimeFormatter;

public class AbstractOscarDataService {
    protected final OscarFhirProperties oscarFhirProperties;
    protected final RestTemplate restTemplate;
    protected final ObjectMapper objectMapper;
    protected static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_DATE;

    public AbstractOscarDataService(OscarFhirProperties oscarFhirProperties) {
        this.oscarFhirProperties = oscarFhirProperties;
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }
}
