package com.phsa.phsalrasmartfhirpatientsummaryapi.services.fhir.bundleServices.fhirBundleProcessor;

import com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors.AbstractBundleProcessor;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Practitioner;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FhirPractitionerBundleProcessor extends AbstractBundleProcessor implements FhirBundleProcessors {

    private final EmrResourcesRequestService emrResourcesRequestService;

    public FhirPractitionerBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
        this.emrResourcesRequestService = emrResourcesRequestService;
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(String practitionerId) {
        Practitioner practitioner = emrResourcesRequestService.getPractitionerResource(practitionerId, null);

        if (practitioner == null) {
            return List.of();
        }

        return List.of(createPractitionerBundleEntry(practitioner));
    }

    private Bundle.BundleEntryComponent createPractitionerBundleEntry(Practitioner practitioner) {
        return new Bundle.BundleEntryComponent()
                .setResource(practitioner)
                .setFullUrl("urn:uuid:" + practitioner.getId());
    }
}
