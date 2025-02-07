package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.generators;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ImmunizationData;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.IMMUNIZATION_PROFILE_URL;

@Slf4j
@Service
public class ImmunizationLocalBundleGenerator extends AbstractBundleGenerator implements BundleGenerator {

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse) {
        List<Bundle.BundleEntryComponent> immunizationEntries = new ArrayList<>();
        List<ImmunizationData> immunizationDataList = patientSummaryResponse.getImmunizationData().getImmunizationDataList();

        if (immunizationDataList == null) {
            return immunizationEntries;
        }

        for (ImmunizationData immunizationData : immunizationDataList) {
            Immunization immunization;
            // Attempt to retrieve the existing immunization from the FHIR server
            immunization = (immunizationData.getImmunizationId() != null && !immunizationData.getImmunizationId().isEmpty())
                    ? createNewImmunizationResource(immunizationData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), immunizationData.getImmunizationId())
                    : createNewImmunizationResource(immunizationData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), null);

            Bundle.BundleEntryComponent immunizationEntry = new Bundle.BundleEntryComponent();
            immunizationEntry.setResource(immunization);
            immunizationEntry.setFullUrl(
                    StringUtils.hasText(immunization.getId())
                            ? immunization.getId()
                            : "urn:uuid:" + UUID.randomUUID()
            );

            immunizationEntries.add(immunizationEntry);
        }

        return immunizationEntries;
    }

    private Immunization createNewImmunizationResource(ImmunizationData immunizationData, String patientId, String patientFullName, String id) {
        Immunization immunization = new Immunization();
        if (StringUtils.hasText(id)) {
            immunization.setId(FULL_URL_BASE + "/Immunization/" + id);
        }

        // Set profile
        immunization.getMeta().addProfile(IMMUNIZATION_PROFILE_URL);

        // Set status
        immunization.setStatus(Immunization.ImmunizationStatus.COMPLETED);

        // Set vaccine code
        if (immunizationData.getAgent() != null) {
            immunization.setVaccineCode(new CodeableConcept().setText(immunizationData.getAgent()));
        }

        // Set patient reference
        immunization.setPatient(new Reference(FULL_URL_BASE + "/Patient/" + patientId).setDisplay(patientFullName));

        // Set occurrence date
        if (immunizationData.getDateAdministered() != null) {
            immunization.setOccurrence(new DateTimeType(immunizationData.getDateAdministered().toString()));
        }

        // Set narrative text
        immunization.getText().setStatus(Narrative.NarrativeStatus.ADDITIONAL)
                .setDivAsString("<div xmlns=\"http://www.w3.org/1999/xhtml\">Additional Notes</div>");

        return immunization;
    }
}
