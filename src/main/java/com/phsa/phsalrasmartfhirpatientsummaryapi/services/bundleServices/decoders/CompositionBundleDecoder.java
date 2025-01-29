package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.decoders;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Composition;
import org.springframework.stereotype.Service;

import java.util.Optional;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.SECTION_ADVANCED_DIRECTIVES_CODE;
import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.SECTION_FAMILY_HISTORY_CODE;

@Service
@Slf4j
public class CompositionBundleDecoder implements BundleDecoder {

    /**
     * Decodes Composition data from a FHIR Bundle and updates the PatientSummaryResponse.
     *
     * @param bundle                 The FHIR Bundle containing the Composition resource.
     * @param patientSummaryResponse The response object to populate with Family History and Advanced Directives.
     * @return Updated PatientSummaryResponse with extracted data.
     */
    @Override
    public PatientSummaryResponse decodeBundle(Bundle bundle, PatientSummaryResponse patientSummaryResponse) {
        if (bundle == null || patientSummaryResponse == null) {
            log.error("Bundle or PatientSummaryResponse is null. Cannot process composition data.");
            return patientSummaryResponse;
        }

        // Extract Composition resource from the bundle
        Optional<Composition> compositionOpt = bundle.getEntry().stream()
                .filter(entry -> entry.getResource() instanceof Composition)
                .map(entry -> (Composition) entry.getResource())
                .findFirst();

        if (compositionOpt.isEmpty()) {
            log.warn("No Composition resource found in the bundle.");
            return patientSummaryResponse;
        }

        Composition composition = compositionOpt.get();

        // Extract Family History and Advanced Directives from Composition sections
        composition.getSection().forEach(section -> {
            if (section.hasCode() && section.getCode().hasCoding()) {
                String sectionCode = section.getCode().getCodingFirstRep().getCode();

                // Extract Family History
                if (sectionCode.equals(SECTION_FAMILY_HISTORY_CODE)) {
                    patientSummaryResponse.setFamilyHistoryData(extractSectionText(section));
                }

                // Extract Advanced Directives
                if (sectionCode.equals(SECTION_ADVANCED_DIRECTIVES_CODE)) {
                    patientSummaryResponse.setAdvancedDirectivesData(extractSectionText(section));
                }
            }
        });

        log.info("Successfully extracted Family History and Advanced Directives from Composition.");
        return patientSummaryResponse;
    }

    /**
     * Extracts the text content from a Composition section.
     *
     * @param section The Composition section.
     * @return Extracted text or "No information available" if empty.
     */
    private String extractSectionText(Composition.SectionComponent section) {
        if (section.hasText() && section.getText().hasDiv()) {
            return section.getText().getDivAsString().replaceAll("<[^>]+>", "").trim(); // Strip HTML tags
        }
        return "No information available";
    }
}
