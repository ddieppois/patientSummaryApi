package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ProblemData;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.*;

@Slf4j
@Service
public class ConditionsBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse) {
        List<Bundle.BundleEntryComponent> conditionEntries = new ArrayList<>();
        List<ProblemData> problemDataList = patientSummaryResponse.getProblemData();

        if (problemDataList == null) {
            return conditionEntries;
        }

        for (ProblemData problemData : problemDataList) {
            Condition condition;
            // Attempt to retrieve the existing condition from the FHIR server
            condition = (problemData.getConditionId() != null && !problemData.getConditionId().isEmpty())
                    ? createNewConditionResource(problemData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), problemData.getConditionId())
                    : createNewConditionResource(problemData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), null);

            updateConditionActiveStatus(condition, problemData.isActive());
            updateConditionNoteField(condition, problemData.getNote());

            Bundle.BundleEntryComponent conditionEntry = new Bundle.BundleEntryComponent();
            conditionEntry.setResource(condition);
            conditionEntry.setFullUrl(
                    StringUtils.hasText(condition.getId())
                            ? condition.getId()
                            : "urn:uuid:" + UUID.randomUUID()
            );

            conditionEntries.add(conditionEntry);
        }

        return conditionEntries;
    }

    private Condition createNewConditionResource(ProblemData problemData, String patientId, String patientFullName, String id) {
        Condition condition = new Condition();
        if (StringUtils.hasText(id)) {
            condition.setId(FULL_URL_BASE + "/Condition/" + id);
        }

        // Set verification status
        condition.setVerificationStatus(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(
                new Coding(CONDITION_VERIFICATION_STATUS_SYSTEM, CONDITION_VERIFICATION_STATUS_CONFIRMED, "Confirmed")
        ));

        // Set category
        condition.addCategory(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(
                new Coding(CONDITION_CATEGORY_SYSTEM, CONDITION_CATEGORY_PROBLEM_LIST, "Problem List Item")
        ));

        // Set problem text as code
        if (problemData.getProblem() != null) {
            condition.setCode(new org.hl7.fhir.r4.model.CodeableConcept().setText(problemData.getProblem()));
        }

        // Set onset date
        if (problemData.getOnsetDate() != null) {
            condition.setOnset(new org.hl7.fhir.r4.model.DateTimeType(problemData.getOnsetDate().toString()));
        }

        // Set patient reference
        condition.setSubject(new Reference(FULL_URL_BASE + "/Patient/" + patientId).setDisplay(patientFullName));

        return condition;
    }

    private void updateConditionActiveStatus(Condition condition, boolean isActive) {
        String clinicalStatusCode = isActive ? CONDITION_CLINICAL_STATUS_ACTIVE : CONDITION_CLINICAL_STATUS_INACTIVE;
        condition.setClinicalStatus(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(
                new Coding(CONDITION_CLINICAL_STATUS_SYSTEM, clinicalStatusCode, clinicalStatusCode)
        ));
    }

    private void updateConditionNoteField(Condition condition, String note) {
        if (note != null && !note.isEmpty()) {
            condition.getNote().clear();
            condition.addNote().setText(note);
        }
    }
}
