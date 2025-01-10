package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ProcedureData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Narrative;
import org.hl7.fhir.r4.model.Procedure;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.PROCEDURE_PROFILE_URL;

@Service
@Slf4j
public class ProceduresBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    public ProceduresBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        List<Bundle.BundleEntryComponent> procedureEntries = new ArrayList<>();
        int counter = 0;

        List<ProcedureData> procedureDataList = (patientSummaryResponse.getProcedureData() != null)
                ? patientSummaryResponse.getProcedureData()
                : Collections.emptyList();

        for (ProcedureData procedureData : procedureDataList) {
            if (procedureData == null) {
                continue;
            }

            Procedure procedure;
            try {
                procedure = (procedureData.getProcedureId() != null && !procedureData.getProcedureId().isEmpty())
                        ? emrResourcesRequestService.getProcedureResource(procedureData.getProcedureId(), authorizationHeader)
                        : createNewProcedureResource(procedureData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), counter++);
            } catch (Exception ex) {
                log.error("Failed to fetch Procedure resource with ID {}: {}", procedureData.getProcedureId(), ex.getMessage());
                procedure = createNewProcedureResource(procedureData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), counter++);
            }

            if (procedureData.getNote() != null && !procedureData.getNote().isEmpty()) {
                updateProcedureNoteField(procedure, procedureData.getNote());
            }

            procedureEntries.add(new Bundle.BundleEntryComponent()
                    .setResource(procedure)
                    .setFullUrl(procedure.getId()));
        }

        return procedureEntries;
    }

    private Procedure createNewProcedureResource(ProcedureData procedureData, String patientId, String patientFullName, int counter) {
        Procedure procedure = new Procedure();
        procedure.setId(FULL_URL_BASE + "/Procedure/" + counter);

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
