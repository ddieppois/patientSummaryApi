package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.decoders;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.MedicationData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.MedicationStatementData;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class MedicationStatementBundleDecoder implements BundleDecoder {

    /**
     * Decodes MedicationStatement data from a FHIR Bundle and updates the PatientSummaryResponse.
     *
     * @param bundle                 The FHIR Bundle containing MedicationStatement resources.
     * @param patientSummaryResponse The response object to populate with medication data.
     * @return Updated PatientSummaryResponse with extracted medications.
     */
    @Override
    public PatientSummaryResponse decodeBundle(Bundle bundle, PatientSummaryResponse patientSummaryResponse) {
        if (bundle == null || patientSummaryResponse == null) {
            log.error("Bundle or PatientSummaryResponse is null. Cannot process medications.");
            return patientSummaryResponse;
        }

        List<MedicationStatementData> medicationStatements = new ArrayList<>();

        // Extract MedicationStatement resources from the bundle
        bundle.getEntry().stream()
                .filter(entry -> entry.getResource() instanceof MedicationStatement)
                .map(entry -> (MedicationStatement) entry.getResource())
                .forEach(medicationStatement -> {
                    MedicationStatementData medicationData = new MedicationStatementData();

                    // Extract Medication ID
                    medicationData.setMedicationId(medicationStatement.getIdElement().getIdPart());

                    // Extract Medication Name
                    if (medicationStatement.hasMedicationCodeableConcept() &&
                            medicationStatement.getMedicationCodeableConcept().hasText()) {
                        medicationData.setMedication(medicationStatement.getMedicationCodeableConcept().getText());
                    }

                    // Extract Dosage
                    if (!medicationStatement.getDosage().isEmpty()) {
                        Dosage dosage = medicationStatement.getDosageFirstRep();
                        if (dosage.hasText()) {
                            medicationData.setDose(parseDoseFromText(dosage.getText()));
                        }
                        if (dosage.getDoseAndRateFirstRep().hasDoseQuantity()) {
                            Quantity quantity = dosage.getDoseAndRateFirstRep().getDoseQuantity();
                            medicationData.setUnit(quantity.getUnit());
                        }
                        if (dosage.hasTiming() && dosage.getTiming().hasCode()) {
                            medicationData.setFrequency(dosage.getTiming().getCode().getText());
                        }
                        if (dosage.hasAsNeededBooleanType()) {
                            medicationData.setPrn(dosage.getAsNeededBooleanType().booleanValue());
                        }
                    }

                    // Extract Indication
                    if (medicationStatement.hasReasonCode() && !medicationStatement.getReasonCode().isEmpty()) {
                        medicationData.setIndication(medicationStatement.getReasonCodeFirstRep().getText());
                    }

                    // Extract Effective Period (Start & End Dates)
                    if (medicationStatement.hasEffectivePeriod()) {
                        Period effectivePeriod = medicationStatement.getEffectivePeriod();
                        if (effectivePeriod.hasStart()) {
                            medicationData.setStartDate(
                                    effectivePeriod.getStart().toInstant().atZone(ZoneId.systemDefault()).toLocalDate());
                        }
                        if (effectivePeriod.hasEnd()) {
                            medicationData.setEndDate(
                                    effectivePeriod.getEnd().toInstant().atZone(ZoneId.systemDefault()).toLocalDate());
                        }
                    }

                    medicationStatements.add(medicationData);
                });

        if (medicationStatements.isEmpty()) {
            log.warn("No medications found in the bundle.");
        }

        // Assign extracted medications to PatientSummaryResponse
        MedicationData medicationData = new MedicationData();
        medicationData.setMedicationStatementList(medicationStatements);
        patientSummaryResponse.setMedicationData(medicationData);
        log.info("Successfully extracted {} medications.", medicationStatements.size());

        return patientSummaryResponse;
    }

    /**
     * Extracts numeric dose value from a dosage text description.
     *
     * @param dosageText The dosage text (e.g., "500 mg 1D").
     * @return Extracted dose value as a Double, or null if not found.
     */
    private Double parseDoseFromText(String dosageText) {
        try {
            String[] parts = dosageText.split(" ");
            for (String part : parts) {
                if (part.matches("\\d+(\\.\\d+)?")) {
                    return Double.parseDouble(part);
                }
            }
        } catch (Exception e) {
            log.warn("Failed to parse dose from text: {}", dosageText);
        }
        return null;
    }
}
