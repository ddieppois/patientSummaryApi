package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.decoders;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ProblemData;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class ConditionBundleDecoder implements BundleDecoder {

    /**
     * Decodes Condition data from a FHIR Bundle and updates the PatientSummaryResponse.
     *
     * @param bundle                 The FHIR Bundle containing Condition resources.
     * @param patientSummaryResponse The response object to populate with problem data.
     * @return Updated PatientSummaryResponse with extracted conditions.
     */
    @Override
    public PatientSummaryResponse decodeBundle(Bundle bundle, PatientSummaryResponse patientSummaryResponse) {
        if (bundle == null || patientSummaryResponse == null) {
            log.error("Bundle or PatientSummaryResponse is null. Cannot process conditions.");
            return patientSummaryResponse;
        }

        List<ProblemData> problemDataList = new ArrayList<>();

        // Extract Condition resources from the bundle
        bundle.getEntry().stream()
                .filter(entry -> entry.getResource() instanceof Condition)
                .map(entry -> (Condition) entry.getResource())
                .forEach(condition -> {
                    ProblemData problemData = new ProblemData();

                    // Extract Condition ID
                    problemData.setConditionId(condition.getIdElement().getIdPart());

                    // Extract problem description
                    if (condition.hasCode() && condition.getCode().hasText()) {
                        problemData.setProblem(condition.getCode().getText());
                    }

                    // Extract clinical status (active/inactive)
                    if (condition.hasClinicalStatus() && !condition.getClinicalStatus().getCoding().isEmpty()) {
                        String clinicalStatusCode = condition.getClinicalStatus().getCodingFirstRep().getCode();
                        problemData.setActive("active".equalsIgnoreCase(clinicalStatusCode));
                    }

                    // Extract onset date
                    if (condition.hasOnsetDateTimeType()) {
                        problemData.setOnsetDate(
                                condition.getOnsetDateTimeType().getValue().toInstant()
                                        .atZone(ZoneId.systemDefault())
                                        .toLocalDate()
                        );
                    }

                    // Extract notes
                    if (!condition.getNote().isEmpty()) {
                        problemData.setNote(condition.getNoteFirstRep().getText());
                    }

                    problemDataList.add(problemData);
                });

        if (problemDataList.isEmpty()) {
            log.warn("No conditions found in the bundle.");
        }

        // Assign extracted conditions to PatientSummaryResponse
        patientSummaryResponse.setProblemData(problemDataList);
        log.info("Successfully extracted {} conditions.", problemDataList.size());

        return patientSummaryResponse;
    }
}
