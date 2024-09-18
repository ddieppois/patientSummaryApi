package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.FhirGenderIdentity;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.PatientDemographicData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Patient;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.FULL_URL_BASE;

@Service
public class PatientBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {
    public PatientBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        PatientDemographicData demographicData = patientSummaryResponse.getPatientDemographicData();
        Bundle.BundleEntryComponent patientEntry = new Bundle.BundleEntryComponent();

        Patient patient = emrResourcesRequestService.getPatientResource(demographicData.getPatientId(), authorizationHeader);
        patient = updatePatientResource(patient, demographicData);
        patient = updateTelecom(patient, demographicData);

        patientEntry.setResource(patient);
        patientEntry.setFullUrl(FULL_URL_BASE + "Patient/" + demographicData.getPatientId());
        return List.of(patientEntry);
    }

    private Patient updatePatientResource(Patient patient, PatientDemographicData demographicData) {
        patient = updatePatientGenderIdentity(patient, demographicData);
        return patient;
    }

    private Patient updatePatientGenderIdentity(Patient patient, PatientDemographicData demographicData) {
        FhirGenderIdentity genderIdentity = FhirGenderIdentity.fromString(demographicData.getGenderIdentity());

        if (genderIdentity != null) {
            patient.getExtension().removeIf(extension -> extension.getUrl().equals("http://hl7.org/fhir/StructureDefinition/individual-genderIdentity"));
            patient.addExtension()
                    .setUrl("http://hl7.org/fhir/StructureDefinition/individual-genderIdentity")
                    .addExtension()
                    .setUrl("value")
                    .setValue(new org.hl7.fhir.r4.model.CodeableConcept()
                            .addCoding(new org.hl7.fhir.r4.model.Coding()
                                    .setSystem(genderIdentity.getSystem())
                                    .setCode(genderIdentity.getCode())
                                    .setDisplay(genderIdentity.getDisplay())
                            )
                    );
        }

        return patient;
    }

    private Patient updateTelecom(Patient patient, PatientDemographicData demographicData) {
        if (demographicData.getHomePhone() != null && !demographicData.getHomePhone().isEmpty()) {
            patient.getTelecom().removeIf(telecom ->
                    "phone".equals(telecom.getSystem()) && "home".equals(telecom.getUse())
            );
            patient.addTelecom()
                    .setSystem(org.hl7.fhir.r4.model.ContactPoint.ContactPointSystem.PHONE)
                    .setValue(demographicData.getHomePhone())
                    .setUse(org.hl7.fhir.r4.model.ContactPoint.ContactPointUse.HOME);
        }

        if (demographicData.getCellPhone() != null && !demographicData.getCellPhone().isEmpty()) {
            patient.getTelecom().removeIf(telecom ->
                    "phone".equals(telecom.getSystem()) && "mobile".equals(telecom.getUse())
            );
            patient.addTelecom()
                    .setSystem(org.hl7.fhir.r4.model.ContactPoint.ContactPointSystem.PHONE)
                    .setValue(demographicData.getCellPhone())
                    .setUse(org.hl7.fhir.r4.model.ContactPoint.ContactPointUse.MOBILE);
        }

        if (demographicData.getEmail() != null && !demographicData.getEmail().isEmpty()) {
            patient.getTelecom().removeIf(telecom ->
                    "email".equals(telecom.getSystem())
            );
            patient.addTelecom()
                    .setSystem(org.hl7.fhir.r4.model.ContactPoint.ContactPointSystem.EMAIL)
                    .setValue(demographicData.getEmail())
                    .setUse(org.hl7.fhir.r4.model.ContactPoint.ContactPointUse.HOME);
        }

        return patient;
    }


}
