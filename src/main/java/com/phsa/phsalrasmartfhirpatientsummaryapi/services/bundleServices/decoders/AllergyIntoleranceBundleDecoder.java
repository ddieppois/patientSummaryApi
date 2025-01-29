package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.decoders;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.AllergiesIntoleranceData;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class AllergyIntoleranceBundleDecoder implements BundleDecoder {

    /**
     * Decodes AllergyIntolerance data from a FHIR Bundle and updates the PatientSummaryResponse.
     *
     * @param bundle                 The FHIR Bundle containing AllergyIntolerance resources.
     * @param patientSummaryResponse The response object to populate with allergy data.
     * @return Updated PatientSummaryResponse with extracted allergy and intolerance information.
     */
    @Override
    public PatientSummaryResponse decodeBundle(Bundle bundle, PatientSummaryResponse patientSummaryResponse) {
        if (bundle == null || patientSummaryResponse == null) {
            log.error("Bundle or PatientSummaryResponse is null. Cannot process allergy data.");
            return patientSummaryResponse;
        }

        List<AllergiesIntoleranceData> allergyDataList = new ArrayList<>();

        // Extract AllergyIntolerance resources from the bundle
        bundle.getEntry().stream()
                .filter(entry -> entry.getResource() instanceof AllergyIntolerance)
                .map(entry -> (AllergyIntolerance) entry.getResource())
                .forEach(allergyIntolerance -> {
                    AllergiesIntoleranceData allergyData = new AllergiesIntoleranceData();

                    // Extract Allergy ID
                    allergyData.setId(allergyIntolerance.getIdElement().getIdPart());

                    // Extract Allergen name
                    if (allergyIntolerance.hasCode() && allergyIntolerance.getCode().hasText()) {
                        allergyData.setAllergen(allergyIntolerance.getCode().getText());
                    }

                    // Extract Reaction
                    if (!allergyIntolerance.getReaction().isEmpty()) {
                        allergyData.setReaction(
                                allergyIntolerance.getReactionFirstRep()
                                        .getManifestationFirstRep()
                                        .getText()
                        );
                    }

                    // Extract Date Identified
                    if (allergyIntolerance.hasOnsetDateTimeType()) {
                        allergyData.setDateIdentified(
                                allergyIntolerance.getOnsetDateTimeType().getValue().toInstant()
                                        .atZone(ZoneId.systemDefault())
                                        .toLocalDate()
                        );
                    }

                    allergyDataList.add(allergyData);
                });

        if (allergyDataList.isEmpty()) {
            log.warn("No allergies or intolerances found in the bundle.");
        }

        // Assign extracted allergies to PatientSummaryResponse
        patientSummaryResponse.setAllergiesIntoleranceData(allergyDataList);
        log.info("Successfully extracted {} allergies/intolerances.", allergyDataList.size());

        return patientSummaryResponse;
    }
}
