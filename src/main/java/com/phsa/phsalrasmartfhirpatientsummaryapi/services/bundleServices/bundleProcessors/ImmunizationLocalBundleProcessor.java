package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ImmunizationData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.IMMUNIZATION_PROFILE_URL;

@Slf4j
@Service
public class ImmunizationLocalBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    public ImmunizationLocalBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        List<Bundle.BundleEntryComponent> immunizationEntries = new ArrayList<>();
        List<ImmunizationData> immunizationDataList = patientSummaryResponse.getImmunizationData();
        int counter = 0;

        if (immunizationDataList == null) {
            return immunizationEntries;
        }

        for (ImmunizationData immunizationData : immunizationDataList) {
            Immunization immunization;
            try {
                // Attempt to retrieve the existing immunization from the FHIR server
                immunization = (immunizationData.getImmunizationId() != null && !immunizationData.getImmunizationId().isEmpty())
                        ? emrResourcesRequestService.getImmunizationResource(immunizationData.getImmunizationId(), authorizationHeader)
                        : createNewImmunizationResource(immunizationData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), counter++);
            } catch (Exception ex) {
                // Log the error and fall back to creating a new Immunization resource
                log.error("Failed to fetch Immunization resource with ID {}: {}", immunizationData.getImmunizationId(), ex.getMessage());
                immunization = createNewImmunizationResource(immunizationData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName(), counter++);
            }

            Bundle.BundleEntryComponent immunizationEntry = new Bundle.BundleEntryComponent();
            immunizationEntry.setResource(immunization);
            immunizationEntry.setFullUrl(immunization.getId());

            immunizationEntries.add(immunizationEntry);
        }

        return immunizationEntries;
    }

    private Immunization createNewImmunizationResource(ImmunizationData immunizationData, String patientId, String patientFullName, int counter) {
        Immunization immunization = new Immunization();
        immunization.setId(FULL_URL_BASE + "/Immunization/" + counter);

        // Set profile
        immunization.getMeta().addProfile(IMMUNIZATION_PROFILE_URL);

        // Set status
        immunization.setStatus(Immunization.ImmunizationStatus.COMPLETED);

        // Set vaccine code
        if (immunizationData.getAgent() != null) {
            immunization.setVaccineCode(new CodeableConcept().setText(immunizationData.getAgent()));
        }

        // Set patient reference
        immunization.setPatient(new Reference("Patient/" + patientId).setDisplay(patientFullName));

        // Set occurrence date
        if (immunizationData.getDateAdministered() != null) {
            immunization.setOccurrence(new DateTimeType(immunizationData.getDateAdministered().toString()));
        }

        // Set narrative text
        immunization.getText().setStatus(Narrative.NarrativeStatus.ADDITIONAL)
                .setDivAsString("<div xmlns=\"http://www.w3.org/1999/xhtml\">Additional Notes</div>");

        return immunization;
    }
}
