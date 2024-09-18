package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ProcedureData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Procedure;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.FULL_URL_BASE;
import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.SNOMED_INFO_SCT_SYSTEM;

@Service
public class ProceduresBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    public ProceduresBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        List<Bundle.BundleEntryComponent> procedureEntries = new ArrayList<>();

        List<ProcedureData> procedureDataList = patientSummaryResponse.getProcedureData();

        for (ProcedureData procedureData : procedureDataList) {
            Procedure procedure;

            if (procedureData.getProcedureId() != null && !procedureData.getProcedureId().isEmpty()) {
                procedure = emrResourcesRequestService.getProcedureResource(procedureData.getProcedureId(), authorizationHeader);
            } else {
                procedure = new Procedure();
                procedure = createNewProcedureResource(procedure, procedureData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName());
            }

            updateProcedureNoteField(procedure, procedureData.getNote());

            Bundle.BundleEntryComponent procedureEntry = new Bundle.BundleEntryComponent();
            procedureEntry.setResource(procedure);
            procedureEntry.setFullUrl(FULL_URL_BASE + "Procedure/" + procedure.getId());

            procedureEntries.add(procedureEntry);
        }

        return procedureEntries;
    }

    private Procedure createNewProcedureResource(Procedure procedure, ProcedureData procedureData, String patientId, String patientFullName) {
        procedure.getMeta().addProfile("http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/procedure-ca-ps");

        // Set status (assuming 'completed')
        procedure.setStatus(Procedure.ProcedureStatus.COMPLETED);

        procedure.setCode(new org.hl7.fhir.r4.model.CodeableConcept()
                .addCoding(new Coding()
                        .setSystem(SNOMED_INFO_SCT_SYSTEM)
                        .setCode(procedureData.getProcedure())
                        .setDisplay(procedureData.getProcedure())
                ).setText(procedureData.getProcedure()));

        if (procedureData.getDatePerformed() != null) {
            procedure.setPerformed(new org.hl7.fhir.r4.model.DateTimeType(procedureData.getDatePerformed().toString()));
        }

        procedure.setSubject(new Reference("Patient/" + patientId).setDisplay(patientFullName));

        return procedure;
    }

    private void updateProcedureNoteField(Procedure procedure, String note) {
        if (note != null && !note.isEmpty()) {
            procedure.getNote().clear();
            procedure.addNote().setText(note);
        }
    }
}
