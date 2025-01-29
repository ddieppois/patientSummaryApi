package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.generators;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;

@RequiredArgsConstructor
public abstract class AbstractBundleGenerator {

    @Value("${emr.fhir.server.base.url}")
    protected String FULL_URL_BASE;

}
