package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.decoders;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.SocialHistoryTypeEnum;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.SocialHistoryData;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class ObservationBundleDecoder implements BundleDecoder {

    /**
     * Decodes Observation data from a FHIR Bundle and updates the PatientSummaryResponse.
     *
     * @param bundle                 The FHIR Bundle containing Observation resources.
     * @param patientSummaryResponse The response object to populate with social history data.
     * @return Updated PatientSummaryResponse with extracted social history observations.
     */
    @Override
    public PatientSummaryResponse decodeBundle(Bundle bundle, PatientSummaryResponse patientSummaryResponse) {
        if (bundle == null || patientSummaryResponse == null) {
            log.error("Bundle or PatientSummaryResponse is null. Cannot process observation data.");
            return patientSummaryResponse;
        }

        List<SocialHistoryData> socialHistoryDataList = new ArrayList<>();

        // Extract Observation resources
        bundle.getEntry().stream()
                .filter(entry -> entry.getResource() instanceof Observation)
                .map(entry -> (Observation) entry.getResource())
                .forEach(observation -> {
                    SocialHistoryData socialHistoryData = new SocialHistoryData();

                    // Extract Observation ID
                    socialHistoryData.setObservationId(observation.getIdElement().getIdPart());

                    // Extract social history type based on LOINC code
                    Optional<SocialHistoryTypeEnum> socialHistoryType = observation.getCode().getCoding().stream()
                            .map(coding -> SocialHistoryTypeEnum.fromCode(coding.getCode()))
                            .filter(Optional::isPresent)
                            .map(Optional::get)
                            .findFirst();

                    if (socialHistoryType.isPresent()) {
                        socialHistoryData.setSocialHistoryType(socialHistoryType.get());
                    } else {
                        log.warn("Skipping unknown Observation with LOINC Code: {}", observation.getCode().getCodingFirstRep().getCode());
                        return;
                    }

                    // Extract textual value
                    if (observation.hasValueStringType()) {
                        socialHistoryData.setText(observation.getValueStringType().getValue());
                    }

                    // Extract notes
                    if (!observation.getNote().isEmpty()) {
                        socialHistoryData.setNote(observation.getNoteFirstRep().getText());
                    }

                    socialHistoryDataList.add(socialHistoryData);
                });

        if (socialHistoryDataList.isEmpty()) {
            log.warn("No relevant social history observations found in the bundle.");
        }

        // Assign the extracted observations to PatientSummaryResponse
        patientSummaryResponse.setSocialHistoryData(socialHistoryDataList);
        log.info("Successfully extracted {} social history observations.", socialHistoryDataList.size());

        return patientSummaryResponse;
    }
}
