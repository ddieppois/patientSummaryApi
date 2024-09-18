package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public abstract class AbstractBundleProcessor {

    protected final EmrResourcesRequestService emrResourcesRequestService;

}
