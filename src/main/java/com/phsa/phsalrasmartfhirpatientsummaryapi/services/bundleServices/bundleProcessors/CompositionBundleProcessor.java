package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.*;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Composition;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.FULL_URL_BASE;

@Service
public class CompositionBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    public CompositionBundleProcessor(EmrResourcesRequestService emrResourcesRequestService) {
        super(emrResourcesRequestService);
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        List<Bundle.BundleEntryComponent> bundleEntries = new ArrayList<>();

        Composition composition = createCompositionResource(patientSummaryResponse);

        Bundle.BundleEntryComponent compositionEntry = new Bundle.BundleEntryComponent();
        compositionEntry.setResource(composition);
        compositionEntry.setFullUrl(FULL_URL_BASE + "Composition/" + composition.getId());

        bundleEntries.add(compositionEntry);

        return bundleEntries;
    }

    private Composition createCompositionResource(PatientSummaryResponse patientSummaryResponse) {
        Composition composition = new Composition();
        composition.setId(patientSummaryResponse.getPatientId());

        composition.getMeta().addProfile("http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/composition-ca-ps");

        composition.setStatus(Composition.CompositionStatus.FINAL);

        composition.setType(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(new Coding()
                        .setSystem("http://loinc.org")
                        .setCode("60591-5")
                        .setDisplay("Patient summary Document"))
                .setText("Patient summary Document"));

        composition.setSubject(new Reference("Patient/" + patientSummaryResponse.getPatientId())
                .setDisplay(patientSummaryResponse.getPatientDemographicData().getFirstName() + " " + patientSummaryResponse.getPatientDemographicData().getLastName()));

        composition.addAuthor(new Reference("Practitioner/" + patientSummaryResponse.getPractitionerId())
                .setDisplay(patientSummaryResponse.getPractitionerData().getFirstName() + " " + patientSummaryResponse.getPractitionerData().getLastName()));

        composition.setDateElement(new org.hl7.fhir.r4.model.DateTimeType(LocalDate.now().toString()));

        composition.setTitle("Patient Summary as of " + LocalDate.now());

        composition.setConfidentiality(Composition.DocumentConfidentiality.N);

        addSections(composition, patientSummaryResponse);

        return composition;
    }

    private void addSections(Composition composition, PatientSummaryResponse patientSummaryResponse) {
        Composition.SectionComponent conditionsSection = createSection("Conditions", "11348-0", "History of Problems");
        for (ProblemData problem : patientSummaryResponse.getProblemData()) {
            conditionsSection.addEntry(new Reference("Condition/" + problem.getConditionId()).setDisplay(problem.getProblem()));
        }
        composition.addSection(conditionsSection);

        Composition.SectionComponent proceduresSection = createSection("Procedures", "47519-4", "Surgical Procedures");
        for (ProcedureData procedure : patientSummaryResponse.getProcedureData()) {
            proceduresSection.addEntry(new Reference("Procedure/" + procedure.getProcedureId()).setDisplay(procedure.getProcedure()));
        }
        composition.addSection(proceduresSection);

        Composition.SectionComponent medicationsSection = createSection("Medications", "10160-0", "History of medication use");
        for (MedicationStatementData medication : patientSummaryResponse.getMedicationData().getMedicationStatementList()) {
            medicationsSection.addEntry(new Reference("MedicationStatement/" + medication.getMedicationId()).setDisplay(medication.getMedication()));
        }
        composition.addSection(medicationsSection);

//        Composition.SectionComponent immunizationsSection = createSection("Immunizations", "11369-6", "History of immunizations");
//        for (ImmunizationData immunization : patientSummaryResponse.getImmunizationData()) {
//            immunizationsSection.addEntry(new Reference("Immunization/" + immunization.getAgent()));
//        }
//        composition.addSection(immunizationsSection);

        Composition.SectionComponent allergiesSection = createSection("Allergies & Intolerances", "48765-2", "Allergies and Adverse Reactions");
        for (AllergiesIntoleranceData allergy : patientSummaryResponse.getAllergiesIntoleranceData()) {
            allergiesSection.addEntry(new Reference("AllergyIntolerance/" + allergy.getId()).setDisplay(allergy.getAllergen()));
        }
        composition.addSection(allergiesSection);
    }

    private Composition.SectionComponent createSection(String title, String code, String display) {
        Composition.SectionComponent section = new Composition.SectionComponent();
        section.setTitle(title);
        section.setCode(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(
                new Coding("http://loinc.org", code, display)));
        return section;
    }
}
