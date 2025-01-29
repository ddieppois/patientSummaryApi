package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ProcedureData;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Narrative;
import org.hl7.fhir.r4.model.Procedure;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.PROCEDURE_PROFILE_URL;

@Service
@Slf4j
public class ProceduresBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse) {
        List<Bundle.BundleEntryComponent> procedureEntries = new ArrayList<>();

        List<ProcedureData> procedureDataList = (patientSummaryResponse.getProcedureData() != null)
                ? patientSummaryResponse.getProcedureData()
                : Collections.emptyList();

        for (ProcedureData procedureData : procedureDataList) {
            if (procedureData == null) {
                continue;
            }

            Procedure procedure;
            procedure = (procedureData.getProcedureId() != null && !procedureData.getProcedureId().isEmpty())
                    ? createNewProcedureResource(procedureData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), procedureData.getProcedureId())
                    : createNewProcedureResource(procedureData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), null);

            if (procedureData.getNote() != null && !procedureData.getNote().isEmpty()) {
                updateProcedureNoteField(procedure, procedureData.getNote());
            }

            Bundle.BundleEntryComponent procedureEntry = new Bundle.BundleEntryComponent();
            procedureEntry.setResource(procedure);
            procedureEntry.setFullUrl(
                    StringUtils.hasText(procedure.getId())
                            ? procedure.getId()
                            : "urn:uuid:" + UUID.randomUUID()
            );

            procedureEntries.add(procedureEntry);

        }

        return procedureEntries;
    }

    private Procedure createNewProcedureResource(ProcedureData procedureData, String patientId, String patientFullName, String id) {
        Procedure procedure = new Procedure();
        if (StringUtils.hasText(id)) {
            procedure.setId(FULL_URL_BASE + "/Procedure/" + id);
        }

        // Add meta profile
        procedure.getMeta().addProfile(PROCEDURE_PROFILE_URL);

        // Set status
        procedure.setStatus(Procedure.ProcedureStatus.COMPLETED);

        // Set plain text for procedure code
        if (procedureData.getProcedure() != null) {
            procedure.setCode(new org.hl7.fhir.r4.model.CodeableConcept()
                    .setText(procedureData.getProcedure()));
        }

        // Set performed date
        if (procedureData.getDatePerformed() != null) {
            procedure.setPerformed(new org.hl7.fhir.r4.model.DateTimeType(procedureData.getDatePerformed().toString()));
        }

        // Set subject reference
        procedure.setSubject(new Reference(FULL_URL_BASE + "/Patient/" + patientId).setDisplay(patientFullName));

        procedure.getText().setStatus(Narrative.NarrativeStatus.ADDITIONAL)
                .setDivAsString("<div xmlns=\"http://www.w3.org/1999/xhtml\">Additional Notes</div>");

        return procedure;
    }

    private void updateProcedureNoteField(Procedure procedure, String note) {
        procedure.getNote().clear();
        procedure.addNote().setText(note);
    }
}
