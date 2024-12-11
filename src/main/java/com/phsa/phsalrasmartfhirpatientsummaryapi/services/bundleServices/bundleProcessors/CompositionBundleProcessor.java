package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Composition;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.FULL_URL_BASE;

@Service
@Slf4j
public class CompositionBundleProcessor {

    public List<Bundle.BundleEntryComponent> processBundleResource(
            List<Bundle.BundleEntryComponent> bundleEntries, String bundleId) {
        Composition composition = createCompositionResource(bundleEntries, bundleId);

        Bundle.BundleEntryComponent compositionEntry = new Bundle.BundleEntryComponent();
        compositionEntry.setResource(composition);
        compositionEntry.setFullUrl(FULL_URL_BASE + "Composition/" + composition.getId());

        // Add composition as the first entry
        List<Bundle.BundleEntryComponent> updatedEntries = new ArrayList<>();
        updatedEntries.add(compositionEntry);
        updatedEntries.addAll(bundleEntries);

        return updatedEntries;
    }

    private Composition createCompositionResource(
            List<Bundle.BundleEntryComponent> bundleEntries, String bundleId) {
        Composition composition = new Composition();
        composition.setId(bundleId);

        composition.getMeta().addProfile("http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/composition-ca-ps");

        composition.setStatus(Composition.CompositionStatus.FINAL);

        composition.setType(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(new Coding()
                        .setSystem("http://loinc.org")
                        .setCode("60591-5")
                        .setDisplay("Patient summary Document"))
                .setText("Patient summary Document"));

        // Set subject from Patient resource in the bundle entries
        bundleEntries.stream()
                .filter(entry -> entry.getResource().fhirType().equals("Patient"))
                .findFirst()
                .ifPresent(patientEntry -> {
                    composition.setSubject(new Reference(patientEntry.getFullUrl())
                            .setDisplay(patientEntry.getResource().getIdElement().getValue()));
                });

        // Set author from Practitioner resource in the bundle entries
        bundleEntries.stream()
                .filter(entry -> entry.getResource().fhirType().equals("Practitioner"))
                .findFirst()
                .ifPresent(practitionerEntry -> {
                    composition.addAuthor(new Reference(practitionerEntry.getFullUrl())
                            .setDisplay(practitionerEntry.getResource().getIdElement().getValue()));
                });

        composition.setDateElement(new org.hl7.fhir.r4.model.DateTimeType(LocalDate.now().toString()));

        composition.setTitle("Patient Summary as of " + LocalDate.now());

        composition.setConfidentiality(Composition.DocumentConfidentiality.N);

        addSections(composition, bundleEntries);

        return composition;
    }

    private void addSections(Composition composition, List<Bundle.BundleEntryComponent> bundleEntries) {
        addSectionForResourceType(composition, bundleEntries, "Condition", "Conditions", "11348-0", "History of Problems");
        addSectionForResourceType(composition, bundleEntries, "Procedure", "Procedures", "47519-4", "Surgical Procedures");
        addSectionForResourceType(composition, bundleEntries, "MedicationStatement", "Medications", "10160-0", "History of medication use");
        addSectionForResourceType(composition, bundleEntries, "Immunization", "Immunizations", "11369-6", "History of immunizations");
        addSectionForResourceType(composition, bundleEntries, "AllergyIntolerance", "Allergies & Intolerances", "48765-2", "Allergies and Adverse Reactions");

        // Add section for Binary (PDF)
        addSectionForResourceType(composition, bundleEntries, "Binary", "Patient Summary PDF", "60591-5", "Patient summary document");
    }

    private void addSectionForResourceType(
            Composition composition, List<Bundle.BundleEntryComponent> bundleEntries,
            String resourceType, String title, String code, String display) {
        List<Reference> references = bundleEntries.stream()
                .filter(entry -> entry.getResource().fhirType().equals(resourceType))
                .map(entry -> new Reference(entry.getFullUrl()))
                .collect(Collectors.toList());

        if (!references.isEmpty()) {
            Composition.SectionComponent section = createSection(title, code, display);
            section.setEntry(references);
            composition.addSection(section);
        }
    }

    private Composition.SectionComponent createSection(String title, String code, String display) {
        Composition.SectionComponent section = new Composition.SectionComponent();
        section.setTitle(title);
        section.setCode(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(
                new Coding("http://loinc.org", code, display)));
        return section;
    }
}
