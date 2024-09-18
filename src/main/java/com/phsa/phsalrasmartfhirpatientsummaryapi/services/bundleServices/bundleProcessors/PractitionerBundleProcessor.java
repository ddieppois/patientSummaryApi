package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Practitioner;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.FULL_URL_BASE;

@Service
public class PractitionerBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {
    public PractitionerBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        Bundle.BundleEntryComponent practitionerEntry = new Bundle.BundleEntryComponent();
        Practitioner practitioner = emrResourcesRequestService.getPractitionerResource(patientSummaryResponse.getPractitionerId(), authorizationHeader);
        practitionerEntry.setResource(practitioner);
        practitionerEntry.setFullUrl(FULL_URL_BASE + "Practitioner/" + patientSummaryResponse.getPractitionerId());
        return List.of(practitionerEntry);
    }
}
