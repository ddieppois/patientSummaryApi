package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.AllergiesIntoleranceData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.*;

@Slf4j
@Service
public class AllergyIntoleranceBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    public AllergyIntoleranceBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        List<Bundle.BundleEntryComponent> allergyEntries = new ArrayList<>();
        int counter = 0;

        List<AllergiesIntoleranceData> allergyDataList = patientSummaryResponse.getAllergiesIntoleranceData();
        if (allergyDataList == null) {
            return allergyEntries;
        }

        for (AllergiesIntoleranceData allergyData : allergyDataList) {
            AllergyIntolerance allergyIntolerance;
            try {
                // Fetch existing AllergyIntolerance resource from FHIR server
                allergyIntolerance = allergyData.getId() != null && !allergyData.getId().isEmpty()
                        ? createNewAllergyIntolerance(new AllergyIntolerance(), allergyData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), allergyData.getId())
                        : createNewAllergyIntolerance(new AllergyIntolerance(), allergyData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), String.valueOf("AI-" + counter++));
            } catch (Exception ex) {
                // Log the error and create a new AllergyIntolerance as fallback
                log.error("Failed to fetch AllergyIntolerance resource with ID {}: {}", allergyData.getId(), ex.getMessage());
                allergyIntolerance = createNewAllergyIntolerance(new AllergyIntolerance(), allergyData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), String.valueOf(counter++));
            }

            Bundle.BundleEntryComponent allergyEntry = new Bundle.BundleEntryComponent();
            allergyEntry.setResource(allergyIntolerance);
            allergyEntry.setFullUrl(allergyIntolerance.getId());

            allergyEntries.add(allergyEntry);
        }

        return allergyEntries;
    }

    private AllergyIntolerance createNewAllergyIntolerance(AllergyIntolerance allergyIntolerance, AllergiesIntoleranceData allergyData, String patientId, String patientFullName, String counter) {
        allergyIntolerance.getMeta().addProfile(ALLERGY_INTOLERANCE_PROFILE_URL);
        allergyIntolerance.setId(FULL_URL_BASE + "/AllergyIntolerance/" + counter);

        allergyIntolerance.setClinicalStatus(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(
                new Coding(ALLERGY_INTOLERANCE_CLINICAL_STATUS_SYSTEM, "active", "Active")
        ));

        allergyIntolerance.setVerificationStatus(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(
                new Coding(ALLERGY_INTOLERANCE_VERIFICATION_STATUS_SYSTEM, "confirmed", "Confirmed")
        ));

        allergyIntolerance.setType(AllergyIntolerance.AllergyIntoleranceType.ALLERGY);

        allergyIntolerance.setCode(new org.hl7.fhir.r4.model.CodeableConcept().setText(allergyData.getAllergen()));

        allergyIntolerance.setPatient(new Reference("Patient/" + patientId).setDisplay(patientFullName));

        if (allergyData.getDateIdentified() != null) {
            allergyIntolerance.setOnset(new org.hl7.fhir.r4.model.DateTimeType(allergyData.getDateIdentified().toString()));
        }

        allergyIntolerance.setAsserter(new Reference("Patient/" + patientId).setDisplay(patientFullName));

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
