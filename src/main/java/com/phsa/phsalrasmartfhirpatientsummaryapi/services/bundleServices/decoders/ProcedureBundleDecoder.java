package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.decoders;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ProcedureData;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Procedure;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class ProcedureBundleDecoder implements BundleDecoder {

    /**
     * Decodes Procedure data from a FHIR Bundle and updates the PatientSummaryResponse.
     *
     * @param bundle                 The FHIR Bundle containing Procedure resources.
     * @param patientSummaryResponse The response object to populate with procedure data.
     * @return Updated PatientSummaryResponse with extracted procedures.
     */
    @Override
    public PatientSummaryResponse decodeBundle(Bundle bundle, PatientSummaryResponse patientSummaryResponse) {
        if (bundle == null || patientSummaryResponse == null) {
            log.error("Bundle or PatientSummaryResponse is null. Cannot process procedures.");
            return patientSummaryResponse;
        }

        List<ProcedureData> procedureDataList = new ArrayList<>();

        // Extract Procedure resources from the bundle
        bundle.getEntry().stream()
                .filter(entry -> entry.getResource() instanceof Procedure)
                .map(entry -> (Procedure) entry.getResource())
                .forEach(procedure -> {
                    ProcedureData procedureData = new ProcedureData();

                    // Extract Procedure ID
                    procedureData.setProcedureId(procedure.getIdElement().getIdPart());

                    // Extract Procedure name
                    if (procedure.hasCode() && procedure.getCode().hasText()) {
                        procedureData.setProcedure(procedure.getCode().getText());
                    }

                    // Extract performed date
                    if (procedure.hasPerformedDateTimeType()) {
                        procedureData.setDatePerformed(
                                procedure.getPerformedDateTimeType().getValue().toInstant()
                                        .atZone(ZoneId.systemDefault())
                                        .toLocalDate()
                        );
                    }

                    // Extract notes
                    if (!procedure.getNote().isEmpty()) {
                        procedureData.setNote(procedure.getNoteFirstRep().getText());
                    }

                    procedureDataList.add(procedureData);
                });

        if (procedureDataList.isEmpty()) {
            log.warn("No procedures found in the bundle.");
        }

        // Assign extracted procedures to PatientSummaryResponse
        patientSummaryResponse.setProcedureData(procedureDataList);
        log.info("Successfully extracted {} procedures.", procedureDataList.size());

        return patientSummaryResponse;
    }
}
