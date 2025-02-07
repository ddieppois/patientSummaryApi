package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.decoders;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ImmunizationData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ImmunizationDataList;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Immunization;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class ImmunizationBundleDecoder implements BundleDecoder {

    /**
     * Decodes Immunization data from a FHIR Bundle and updates the PatientSummaryResponse.
     *
     * @param bundle                 The FHIR Bundle containing Immunization resources.
     * @param patientSummaryResponse The response object to populate with immunization data.
     * @return Updated PatientSummaryResponse with extracted immunization information.
     */
    @Override
    public PatientSummaryResponse decodeBundle(Bundle bundle, PatientSummaryResponse patientSummaryResponse) {
        if (bundle == null || patientSummaryResponse == null) {
            log.error("Bundle or PatientSummaryResponse is null. Cannot process immunization data.");
            return patientSummaryResponse;
        }

        List<ImmunizationData> immunizationDataList = new ArrayList<>();

        // Extract Immunization resources from the bundle
        bundle.getEntry().stream()
                .filter(entry -> entry.getResource() instanceof Immunization)
                .map(entry -> (Immunization) entry.getResource())
                .forEach(immunization -> {
                    ImmunizationData immunizationData = new ImmunizationData();

                    // Extract Immunization ID
                    immunizationData.setImmunizationId(immunization.getIdElement().getIdPart());

                    // Extract vaccine agent name
                    if (immunization.hasVaccineCode() && immunization.getVaccineCode().hasText()) {
                        immunizationData.setAgent(immunization.getVaccineCode().getText());
                    }

                    // Extract Date Administered
                    if (immunization.hasOccurrenceDateTimeType()) {
                        immunizationData.setDateAdministered(
                                immunization.getOccurrenceDateTimeType().getValue().toInstant()
                                        .atZone(ZoneId.systemDefault())
                                        .toLocalDate()
                        );
                    }

                    immunizationDataList.add(immunizationData);
                });

        if (immunizationDataList.isEmpty()) {
            log.warn("No immunizations found in the bundle.");
        }

        // Assign extracted immunizations to PatientSummaryResponse
        ImmunizationDataList immunizationData = new ImmunizationDataList();
        immunizationData.setImmunizationDataList(immunizationDataList);
        immunizationData.setNote("");

        patientSummaryResponse.setImmunizationData(immunizationData);
        log.info("Successfully extracted {} immunizations.", immunizationDataList.size());

        return patientSummaryResponse;
    }
}
