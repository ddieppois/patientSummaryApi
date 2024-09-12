package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;

public class ImmunizationEmrDataService extends AbstractEmrDataService implements EmrDataService {
    public ImmunizationEmrDataService(EmrFhirProperties emrFhirProperties) {
        super(emrFhirProperties);
    }

    @Override
    public void processData(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {

    }
}
