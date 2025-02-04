package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.generators;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.MedicationStatementData;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.MEDICATION_STATEMENT_PROFILE_URL;
import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.MEDICATION_STATEMENT_SYSTEM;

@Slf4j
@Service
public class MedicationStatementBundleGenerator extends AbstractBundleGenerator implements BundleGenerator {

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse) {
        List<Bundle.BundleEntryComponent> medicationEntries = new ArrayList<>();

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
            // Try to fetch the MedicationStatement from the FHIR server
            medicationStatement = (medicationData.getMedicationId() != null && !medicationData.getMedicationId().isEmpty())
                    ? createNewMedicationStatement(medicationData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), medicationData.getMedicationId())
                    : createNewMedicationStatement(medicationData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), null);

            Bundle.BundleEntryComponent medicationEntry = new Bundle.BundleEntryComponent();
            medicationEntry.setResource(medicationStatement);
            medicationEntry.setFullUrl(
                    StringUtils.hasText(medicationStatement.getId())
                            ? medicationStatement.getId()
                            : "urn:uuid:" + UUID.randomUUID()
            );

            medicationEntries.add(medicationEntry);
        }

        return medicationEntries;
    }

    private MedicationStatement createNewMedicationStatement(MedicationStatementData medicationData, String patientId, String patientFullName, String id) {
        MedicationStatement medicationStatement = new MedicationStatement();
        if (StringUtils.hasText(id)) {
            medicationStatement.setId(FULL_URL_BASE + "/MedicationStatement/" + id);
        }
        medicationStatement.getMeta().addProfile(MEDICATION_STATEMENT_PROFILE_URL);

        medicationStatement.setStatus(MedicationStatement.MedicationStatementStatus.ACTIVE);
        CodeableConcept medicationCodeableConcept = new CodeableConcept();
        if (StringUtils.hasText(medicationData.getDin())) {
            medicationCodeableConcept.setCoding(List.of(
                    new Coding()
                            .setSystem(MEDICATION_STATEMENT_SYSTEM)
                            .setCode(medicationData.getDin())
                            .setDisplay(medicationData.getDisplay())
            ));
        }
        medicationCodeableConcept.setText(medicationData.getMedication());
        medicationStatement.setMedication(medicationCodeableConcept);

        medicationStatement.setSubject(new Reference(FULL_URL_BASE + "/Patient/" + patientId).setDisplay(patientFullName));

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
}
