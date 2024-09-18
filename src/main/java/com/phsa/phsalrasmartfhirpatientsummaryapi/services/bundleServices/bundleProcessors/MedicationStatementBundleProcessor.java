package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.MedicationStatementData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.FULL_URL_BASE;
import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.UNKOWN_SYSTEM;

@Service
public class MedicationStatementBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    public MedicationStatementBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        List<Bundle.BundleEntryComponent> medicationEntries = new ArrayList<>();

        List<MedicationStatementData> medicationDataList = patientSummaryResponse.getMedicationData().getMedicationStatementList();
        String medicationNote = patientSummaryResponse.getMedicationData().getNote();

        for (MedicationStatementData medicationData : medicationDataList) {
            MedicationStatement medicationStatement;

            if (medicationData.getMedicationId() != null && !medicationData.getMedicationId().isEmpty()) {
                medicationStatement = emrResourcesRequestService.getMedicationStatementResource(medicationData.getMedicationId(), authorizationHeader);
            } else {
                medicationStatement = new MedicationStatement();
                medicationStatement = createNewMedicationStatement(medicationStatement, medicationData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), medicationNote);
            }

            // Create a new BundleEntryComponent for this medication statement
            Bundle.BundleEntryComponent medicationEntry = new Bundle.BundleEntryComponent();
            medicationEntry.setResource(medicationStatement);
            medicationEntry.setFullUrl(FULL_URL_BASE + "MedicationStatement/" + medicationStatement.getId());

            // Add the entry to the list of medication entries
            medicationEntries.add(medicationEntry);
        }

        return medicationEntries;
    }

    private MedicationStatement createNewMedicationStatement(MedicationStatement medicationStatement, MedicationStatementData medicationData, String patientId, String patientFullName, String medicationNote) {
        medicationStatement.getMeta().addProfile("http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/medicationstatement-ca-ps");

        medicationStatement.setStatus(MedicationStatement.MedicationStatementStatus.ACTIVE);

        medicationStatement.setMedication(new org.hl7.fhir.r4.model.CodeableConcept()
                .addCoding(new Coding()
                        .setSystem(UNKOWN_SYSTEM)
                        .setCode(medicationData.getMedication())
                        .setDisplay(medicationData.getMedication())
                ).setText(medicationData.getMedication()));

        medicationStatement.setSubject(new Reference("Patient/" + patientId).setDisplay(patientFullName));

        if (medicationData.getStartDate() != null) {
            medicationStatement.setEffective(new org.hl7.fhir.r4.model.DateTimeType(medicationData.getStartDate().toString()));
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
        medicationStatement.getDosage().clear();

        Dosage dosage = new Dosage();
        dosage.setText(medicationData.getDose() + " " + medicationData.getUnit() + " " + medicationData.getFrequency());

        dosage.setAsNeeded(new org.hl7.fhir.r4.model.BooleanType(medicationData.isPrn()));

        dosage.getDoseAndRateFirstRep().getDoseQuantity()
                .setValue(Double.parseDouble(medicationData.getDose()))  // Parsing dose as double
                .setUnit(medicationData.getUnit())
                .setSystem("http://unitsofmeasure.org")
                .setCode(medicationData.getUnit());

        medicationStatement.addDosage(dosage);

    }
}
