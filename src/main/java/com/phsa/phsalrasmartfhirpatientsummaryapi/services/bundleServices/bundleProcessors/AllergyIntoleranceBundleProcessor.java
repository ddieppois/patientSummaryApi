package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.AllergiesIntoleranceData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import org.hl7.fhir.r4.model.AllergyIntolerance;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.FULL_URL_BASE;
import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.SNOMED_INFO_SCT_SYSTEM;

@Service
public class AllergyIntoleranceBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    public AllergyIntoleranceBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        List<Bundle.BundleEntryComponent> allergyEntries = new ArrayList<>();

        List<AllergiesIntoleranceData> allergyDataList = patientSummaryResponse.getAllergiesIntoleranceData();
        if (allergyDataList == null) {
            return allergyEntries;
        }

        for (AllergiesIntoleranceData allergyData : allergyDataList) {
            AllergyIntolerance allergyIntolerance = allergyData.getId() != null && !allergyData.getId().isEmpty()
                    ? emrResourcesRequestService.getAllergyIntoleranceResource(allergyData.getId(), authorizationHeader)
                    : createNewAllergyIntolerance(new AllergyIntolerance(), allergyData, patientSummaryResponse.getPatientId(), patientSummaryResponse.getPatientFullName());

            if (allergyData.getId() != null && !allergyData.getId().isEmpty()) {
                updateAllergyReaction(allergyIntolerance, allergyData.getReaction());
            }

            Bundle.BundleEntryComponent allergyEntry = new Bundle.BundleEntryComponent();
            allergyEntry.setResource(allergyIntolerance);
            allergyEntry.setFullUrl(FULL_URL_BASE + "AllergyIntolerance/" + allergyIntolerance.getId());

            allergyEntries.add(allergyEntry);
        }

        return allergyEntries;
    }

    private AllergyIntolerance createNewAllergyIntolerance(AllergyIntolerance allergyIntolerance, AllergiesIntoleranceData allergyData, String patientId, String patientFullName) {
        allergyIntolerance.getMeta().addProfile("http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/allergyintolerance-ca-ps");

        allergyIntolerance.setClinicalStatus(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(
                new Coding("http://terminology.hl7.org/CodeSystem/allergyintolerance-clinical", "active", "Active")
        ));

        allergyIntolerance.setVerificationStatus(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(
                new Coding("http://terminology.hl7.org/CodeSystem/allergyintolerance-verification", "confirmed", "Confirmed")
        ));

        allergyIntolerance.setType(AllergyIntolerance.AllergyIntoleranceType.ALLERGY);

        allergyIntolerance.setCode(new org.hl7.fhir.r4.model.CodeableConcept()
                .addCoding(new Coding()
                        .setSystem(SNOMED_INFO_SCT_SYSTEM)
                        .setCode(allergyData.getAllergen())
                        .setDisplay(allergyData.getAllergen())));

        allergyIntolerance.setPatient(new Reference("Patient/" + patientId).setDisplay(patientFullName));

        if (allergyData.getDateIdentified() != null) {
            allergyIntolerance.setOnset(new org.hl7.fhir.r4.model.DateTimeType(allergyData.getDateIdentified().toString()));
        }

        allergyIntolerance.setAsserter(new Reference("Patient/" + patientId).setDisplay(patientFullName));

        if (allergyData.getReaction() != null && !allergyData.getReaction().isEmpty()) {
            updateAllergyReaction(allergyIntolerance, allergyData.getReaction());
        }

        return allergyIntolerance;
    }

    private void updateAllergyReaction(AllergyIntolerance allergyIntolerance, String reaction) {
        if (reaction != null && !reaction.isEmpty()) {
            allergyIntolerance.getReaction().clear();

            AllergyIntolerance.AllergyIntoleranceReactionComponent reactionComponent = new AllergyIntolerance.AllergyIntoleranceReactionComponent();
            reactionComponent.addManifestation(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(
                    new Coding(SNOMED_INFO_SCT_SYSTEM, reaction, reaction)
            ));

            allergyIntolerance.addReaction(reactionComponent);
        }
    }
}
