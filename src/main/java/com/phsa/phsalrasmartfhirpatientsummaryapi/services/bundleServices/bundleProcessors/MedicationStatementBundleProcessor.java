package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.MedicationStatementData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.FULL_URL_BASE;
import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.MEDICATION_STATEMENT_PROFILE_URL;

@Slf4j
@Service
public class MedicationStatementBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    public MedicationStatementBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        List<Bundle.BundleEntryComponent> medicationEntries = new ArrayList<>();
        int counter = 0;

        if (patientSummaryResponse == null || patientSummaryResponse.getMedicationData() == null) {
            return medicationEntries;
        }

        List<MedicationStatementData> medicationDataList = patientSummaryResponse.getMedicationData().getMedicationStatementList();

        if (medicationDataList == null) {
            return medicationEntries;
        }

        for (MedicationStatementData medicationData : medicationDataList) {
            if (medicationData == null) {
                continue;
            }

            MedicationStatement medicationStatement;
            try {
                // Try to fetch the MedicationStatement from the FHIR server
                medicationStatement = (medicationData.getMedicationId() != null && !medicationData.getMedicationId().isEmpty())
                        ? emrResourcesRequestService.getMedicationStatementResource(medicationData.getMedicationId(), authorizationHeader)
                        : createNewMedicationStatement(medicationData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), counter++);
            } catch (Exception ex) {
                // Log the error and create a new MedicationStatement as fallback
                log.error("Failed to fetch MedicationStatement resource with ID {}: {}", medicationData.getMedicationId(), ex.getMessage());
                medicationStatement = createNewMedicationStatement(medicationData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), counter++);
            }

            // Remove contained node if present
            removeContainedNode(medicationStatement);

            Bundle.BundleEntryComponent medicationEntry = new Bundle.BundleEntryComponent();
            medicationEntry.setResource(medicationStatement);
            medicationEntry.setFullUrl(FULL_URL_BASE + "MedicationStatement/" + (medicationStatement.getId() != null ? medicationStatement.getId() : "new"));

            medicationEntries.add(medicationEntry);
        }

        return medicationEntries;
    }

    private MedicationStatement createNewMedicationStatement(MedicationStatementData medicationData, String patientId, String patientFullName, int counter) {
        MedicationStatement medicationStatement = new MedicationStatement();
        medicationStatement.setId("MedicationStatement-" + counter + "-" + patientId);
        medicationStatement.getMeta().addProfile(MEDICATION_STATEMENT_PROFILE_URL);

        medicationStatement.setStatus(MedicationStatement.MedicationStatementStatus.ACTIVE);
        medicationStatement.setMedication(new CodeableConcept().setText(medicationData.getMedication()));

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

        return medicationStatement;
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

        medicationStatement.addDosage(dosage);
    }

    private void removeContainedNode(MedicationStatement medicationStatement) {
        if (medicationStatement.hasContained()) {
            medicationStatement.getContained().clear();
        }
    }
}
