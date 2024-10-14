package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.FhirGenderIdentity;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.PatientDemographicData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.Patient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.FULL_URL_BASE;
import static org.hl7.fhir.r4.model.ContactPoint.ContactPointSystem;
import static org.hl7.fhir.r4.model.ContactPoint.ContactPointUse;

@Service
public class PatientBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    public PatientBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        PatientDemographicData demographicData = patientSummaryResponse.getPatientDemographicData();
        if (demographicData == null) {
            return List.of();
        }

        Patient patient = emrResourcesRequestService.getPatientResource(demographicData.getPatientId(), authorizationHeader);
        updatePatientGenderIdentity(patient, demographicData);
        updateTelecom(patient, demographicData);

        Bundle.BundleEntryComponent patientEntry = new Bundle.BundleEntryComponent()
                .setResource(patient)
                .setFullUrl(FULL_URL_BASE + "Patient/" + demographicData.getPatientId());

        return List.of(patientEntry);
    }

    private void updatePatientGenderIdentity(Patient patient, PatientDemographicData demographicData) {
        FhirGenderIdentity genderIdentity = FhirGenderIdentity.fromString(demographicData.getGenderIdentity());
        if (genderIdentity != null) {
            patient.getExtension().removeIf(extension ->
                    "http://hl7.org/fhir/StructureDefinition/individual-genderIdentity".equals(extension.getUrl()));

            patient.addExtension()
                    .setUrl("http://hl7.org/fhir/StructureDefinition/individual-genderIdentity")
                    .addExtension("value", new org.hl7.fhir.r4.model.CodeableConcept()
                            .addCoding(new org.hl7.fhir.r4.model.Coding()
                                    .setSystem(genderIdentity.getSystem())
                                    .setCode(genderIdentity.getCode())
                                    .setDisplay(genderIdentity.getDisplay())
                            )
                    );
        }
    }

    private void updateTelecom(Patient patient, PatientDemographicData demographicData) {
        // Home Phone - Set to Phone system and Home use
        if (demographicData.getHomePhone() != null && !demographicData.getHomePhone().isEmpty()) {
            patient.getTelecom().removeIf(telecom ->
                    telecom.getSystem() == ContactPoint.ContactPointSystem.PHONE && telecom.getUse() == ContactPoint.ContactPointUse.HOME
            );
            patient.addTelecom()
                    .setSystem(ContactPoint.ContactPointSystem.PHONE)
                    .setValue(demographicData.getHomePhone())
                    .setUse(ContactPoint.ContactPointUse.HOME);
        }

        // Cell Phone - Set to Phone system and Mobile use
        if (demographicData.getCellPhone() != null && !demographicData.getCellPhone().isEmpty()) {
            patient.getTelecom().removeIf(telecom ->
                    telecom.getSystem() == ContactPoint.ContactPointSystem.PHONE && telecom.getUse() == ContactPoint.ContactPointUse.MOBILE
            );
            patient.addTelecom()
                    .setSystem(ContactPoint.ContactPointSystem.PHONE)
                    .setValue(demographicData.getCellPhone())
                    .setUse(ContactPoint.ContactPointUse.MOBILE);
        }

        // Email - Set to Email system and Home use
        if (demographicData.getEmail() != null && !demographicData.getEmail().isEmpty()) {
            patient.getTelecom().removeIf(telecom ->
                    telecom.getSystem() == ContactPoint.ContactPointSystem.EMAIL && telecom.getUse() == ContactPoint.ContactPointUse.HOME
            );
            patient.addTelecom()
                    .setSystem(ContactPoint.ContactPointSystem.EMAIL)
                    .setValue(demographicData.getEmail())
                    .setUse(ContactPoint.ContactPointUse.HOME);
        }
    }

}
