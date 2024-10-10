package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ProblemData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.FULL_URL_BASE;

@Service
public class ConditionsBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    public ConditionsBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        List<Bundle.BundleEntryComponent> conditionEntries = new ArrayList<>();

        List<ProblemData> problemDataList = patientSummaryResponse.getProblemData();

        for (ProblemData problemData : problemDataList) {
            Condition condition;
            Bundle.BundleEntryComponent conditionEntry = new Bundle.BundleEntryComponent();

            if (problemData.getConditionId() != null && !problemData.getConditionId().isEmpty()) {
                condition = emrResourcesRequestService.getConditionResource(problemData.getConditionId(), authorizationHeader);
            } else {
                condition = new Condition();
                condition = createNewConditionResource(condition, problemData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName());
                conditionEntry.setFullUrl(FULL_URL_BASE + "Condition/" + condition.getId());
            }

            updateConditionActiveStatus(condition, problemData.isActive());
            updateConditionNoteField(condition, problemData.getNote());


            conditionEntry.setResource(condition);


            conditionEntries.add(conditionEntry);
        }

        return conditionEntries;
    }

    private Condition createNewConditionResource(Condition condition, ProblemData problemData, String patientId, String patientFullName) {
        String clinicalStatusCode = problemData.isActive() ? "active" : "inactive";
        condition.setClinicalStatus(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(
                new Coding("http://terminology.hl7.org/CodeSystem/condition-clinical", clinicalStatusCode, clinicalStatusCode)
        ));

        // Set verification status (assuming "confirmed" for this example)
        condition.setVerificationStatus(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(
                new Coding("http://terminology.hl7.org/CodeSystem/condition-ver-status", "confirmed", "Confirmed")
        ));

        condition.addCategory(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(
                new Coding("http://terminology.hl7.org/CodeSystem/condition-category", "problem-list-item", "Problem List Item")
        ));

        condition.setCode(new org.hl7.fhir.r4.model.CodeableConcept().setText(problemData.getProblem()));

        if (problemData.getOnsetDate() != null) {
            condition.setOnset(new org.hl7.fhir.r4.model.DateTimeType(problemData.getOnsetDate().toString()));
        }

        condition.setSubject(new Reference("Patient/" + patientId).setDisplay(patientFullName));

        return condition;
    }

    private void updateConditionActiveStatus(Condition condition, boolean isActive) {
        String clinicalStatusCode = isActive ? "active" : "inactive";
        condition.setClinicalStatus(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(
                new Coding("http://terminology.hl7.org/CodeSystem/condition-clinical", clinicalStatusCode, clinicalStatusCode)
        ));
    }

    private void updateConditionNoteField(Condition condition, String note) {
        if (note != null && !note.isEmpty()) {
            condition.getNote().clear();
            condition.addNote().setText(note);
        }
    }
}
