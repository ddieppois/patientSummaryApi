package com.phsa.phsalrasmartfhirpatientsummaryapi.services.oscarServices;

import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.OscarFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.oscarModels.PractitionerData;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class PractitionerOscarDataService extends AbstractOscarDataService implements OscarDataService {

    public PractitionerOscarDataService(OscarFhirProperties oscarFhirProperties) {
        super(oscarFhirProperties);
    }

    @Override
    public void processData(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        if (!StringUtils.isEmpty(patientSummaryResponse.getPatientDemographicData().getFamilyDoctorReference())) {
            patientSummaryResponse.setPractitionerId(patientSummaryResponse.getPatientDemographicData().getFamilyDoctorReference());
            String fullUrl = oscarFhirProperties.getServerBaseUrl() + oscarFhirProperties.getEndpointPractitioner() + "/" + patientSummaryResponse.getPractitionerId();

            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", authorizationHeader);
            HttpEntity<String> entity = new HttpEntity<>(headers);

            PractitionerData practitionerData = new PractitionerData();


        } else {
            log.error("No family doctor reference found for patient: {}", patientSummaryResponse.getPatientId());
        }
    }
}
