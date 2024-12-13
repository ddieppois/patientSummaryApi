package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.MedicationStatementData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.UNKOWN_SYSTEM;

@Service
public class MedicationStatementBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    public MedicationStatementBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        List<Bundle.BundleEntryComponent> medicationEntries = new ArrayList<>();

        if (patientSummaryResponse == null || patientSummaryResponse.getMedicationData() == null) {
            return medicationEntries;
        }

        List<MedicationStatementData> medicationDataList = patientSummaryResponse.getMedicationData().getMedicationStatementList();
        String medicationNote = patientSummaryResponse.getMedicationData().getNote();

        if (medicationDataList == null) {
            return medicationEntries;
        }

        for (MedicationStatementData medicationData : medicationDataList) {
            if (medicationData == null) {
                continue;
            }

            MedicationStatement medicationStatement = (medicationData.getMedicationId() != null && !medicationData.getMedicationId().isEmpty())
                    ? emrResourcesRequestService.getMedicationStatementResource(medicationData.getMedicationId(), authorizationHeader)
                    : createNewMedicationStatement(medicationData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), medicationNote);

            // Remove the contained node
            removeContainedNode(medicationStatement);

            Bundle.BundleEntryComponent medicationEntry = new Bundle.BundleEntryComponent();
            medicationEntry.setResource(medicationStatement);
            medicationEntry.setFullUrl(medicationStatement.getId());

            medicationEntries.add(medicationEntry);
        }

        return medicationEntries;
    }

    private MedicationStatement createNewMedicationStatement(MedicationStatementData medicationData, String patientId, String patientFullName, String medicationNote) {
        MedicationStatement medicationStatement = new MedicationStatement();
        medicationStatement.getMeta().addProfile("http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/medicationstatement-ca-ps");

        medicationStatement.setStatus(MedicationStatement.MedicationStatementStatus.ACTIVE);
        medicationStatement.setMedication(new CodeableConcept().addCoding(new Coding()
                .setSystem(UNKOWN_SYSTEM)
                .setCode(medicationData.getMedication())
                .setDisplay(medicationData.getMedication())
        ).setText(medicationData.getMedication()));

        medicationStatement.setSubject(new Reference("Patient/" + patientId).setDisplay(patientFullName));

        if (medicationData.getStartDate() != null || medicationData.getEndDate() != null) {
            Period effectivePeriod = new Period();
            if (medicationData.getStartDate() != null) {
                effectivePeriod.setStartElement(new DateTimeType(medicationData.getStartDate().toString()));
            }
            if (medicationData.getEndDate() != null) {
                effectivePeriod.setEndElement(new DateTimeType(medicationData.getEndDate().toString()));
            }
            medicationStatement.setEffective(effectivePeriod);
        }

        updateMedicationDetails(medicationStatement, medicationData);
        updateMedicationNoteField(medicationStatement, medicationNote);

        return medicationStatement;
    }

    private void updateMedicationNoteField(MedicationStatement medicationStatement, String note) {
        if (note != null && !note.isEmpty()) {
            medicationStatement.getNote().clear();
            medicationStatement.addNote().setText(note);
        }
    }

    private void updateMedicationDetails(MedicationStatement medicationStatement, MedicationStatementData medicationData) {
        Dosage dosage = new Dosage();
        dosage.setText(medicationData.getDose() + " " + medicationData.getUnit() + " " + medicationData.getFrequency());
        dosage.setAsNeeded(new BooleanType(medicationData.isPrn()));

        if (medicationData.getDose() != null) {
            dosage.getDoseAndRateFirstRep().getDoseQuantity()
                    .setValue(medicationData.getDose())
                    .setUnit(medicationData.getUnit())
                    .setSystem("http://unitsofmeasure.org")
                    .setCode(medicationData.getUnit());
        }

        if (medicationData.getIndication() != null && !medicationData.getIndication().isEmpty()) {
            dosage.getRoute().addCoding()
                    .setDisplay(medicationData.getIndication());
        }

        medicationStatement.addDosage(dosage);
    }

    /**
     * Removes the contained node from the given MedicationStatement resource.
     *
     * @param medicationStatement the MedicationStatement resource to modify
     */
    private void removeContainedNode(MedicationStatement medicationStatement) {
        if (medicationStatement.hasContained()) {
            medicationStatement.getContained().clear();
        }
    }
}
