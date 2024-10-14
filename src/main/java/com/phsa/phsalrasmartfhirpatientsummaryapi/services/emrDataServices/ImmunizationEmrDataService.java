package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import org.springframework.web.client.RestTemplate;

public class ImmunizationEmrDataService extends AbstractEmrDataService implements EmrDataService {
    public ImmunizationEmrDataService(EmrFhirProperties emrFhirProperties, RestTemplate restTemplate) {
        super(emrFhirProperties, restTemplate);
    }

    @Override
    public void processData(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {

    }
}
