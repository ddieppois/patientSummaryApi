package com.phsa.phsalrasmartfhirpatientsummaryapi.configuration;

import ca.uhn.fhir.context.FhirContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FhirContextR4 {
    @Bean
    public FhirContext fhirContext() {
        return FhirContext.forR4();
    }
}
