package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;

@RequiredArgsConstructor
public abstract class AbstractBundleProcessor {

    @Value("${emr.fhir.server.base.url}")
    protected String FULL_URL_BASE;
    protected final EmrResourcesRequestService emrResourcesRequestService;

}
