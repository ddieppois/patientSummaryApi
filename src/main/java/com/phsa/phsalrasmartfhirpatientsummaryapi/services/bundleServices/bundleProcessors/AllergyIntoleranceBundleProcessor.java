package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.AllergiesIntoleranceData;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.*;

@Slf4j
@Service
public class AllergyIntoleranceBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse) {
        List<Bundle.BundleEntryComponent> allergyEntries = new ArrayList<>();

        List<AllergiesIntoleranceData> allergyDataList = patientSummaryResponse.getAllergiesIntoleranceData();
        if (allergyDataList == null) {
            return allergyEntries;
        }

        for (AllergiesIntoleranceData allergyData : allergyDataList) {
            AllergyIntolerance allergyIntolerance = allergyData.getId() != null && !allergyData.getId().isEmpty()
                    ? createNewAllergyIntolerance(new AllergyIntolerance(), allergyData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), allergyData.getId())
                    : createNewAllergyIntolerance(new AllergyIntolerance(), allergyData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), null);

            Bundle.BundleEntryComponent allergyEntry = new Bundle.BundleEntryComponent();
            allergyEntry.setResource(allergyIntolerance);
            allergyEntry.setFullUrl(
                    StringUtils.hasText(allergyIntolerance.getId())
                            ? allergyIntolerance.getId()
                            : "urn:uuid:" + UUID.randomUUID()
            );

            allergyEntries.add(allergyEntry);
        }

        return allergyEntries;
    }

    private AllergyIntolerance createNewAllergyIntolerance(AllergyIntolerance allergyIntolerance, AllergiesIntoleranceData allergyData, String patientId, String patientFullName, String id) {
        allergyIntolerance.getMeta().addProfile(ALLERGY_INTOLERANCE_PROFILE_URL);

        if (StringUtils.hasText(id)) {
            allergyIntolerance.setId(FULL_URL_BASE + "/AllergyIntolerance/" + id);
        }

        allergyIntolerance.setClinicalStatus(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(
                new Coding(ALLERGY_INTOLERANCE_CLINICAL_STATUS_SYSTEM, "active", "Active")
        ));

        allergyIntolerance.setVerificationStatus(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(
                new Coding(ALLERGY_INTOLERANCE_VERIFICATION_STATUS_SYSTEM, "confirmed", "Confirmed")
        ));

        allergyIntolerance.setType(AllergyIntolerance.AllergyIntoleranceType.ALLERGY);

        allergyIntolerance.setCode(new org.hl7.fhir.r4.model.CodeableConcept().setText(allergyData.getAllergen()));

        allergyIntolerance.setPatient(new Reference(FULL_URL_BASE + "/Patient/" + patientId).setDisplay(patientFullName));

        if (allergyData.getDateIdentified() != null) {
            allergyIntolerance.setOnset(new org.hl7.fhir.r4.model.DateTimeType(allergyData.getDateIdentified().toString()));
        }

        allergyIntolerance.setAsserter(new Reference(FULL_URL_BASE + "/Patient/" + patientId).setDisplay(patientFullName));

        if (allergyData.getReaction() != null && !allergyData.getReaction().isEmpty()) {
            updateAllergyReaction(allergyIntolerance, allergyData.getReaction());
        }

        allergyIntolerance.getText().setStatus(Narrative.NarrativeStatus.ADDITIONAL)
                .setDivAsString("<div xmlns=\"http://www.w3.org/1999/xhtml\">Additional Notes</div>");

        return allergyIntolerance;
    }

    private void updateAllergyReaction(AllergyIntolerance allergyIntolerance, String reaction) {
        if (reaction != null && !reaction.isEmpty()) {
            allergyIntolerance.getReaction().clear();

            AllergyIntolerance.AllergyIntoleranceReactionComponent reactionComponent = new AllergyIntolerance.AllergyIntoleranceReactionComponent();
            reactionComponent.addManifestation(new org.hl7.fhir.r4.model.CodeableConcept().setText(reaction));

            allergyIntolerance.addReaction(reactionComponent);
        }
    }
}
