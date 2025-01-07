package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.text.StringEscapeUtils;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Composition;
import org.hl7.fhir.r4.model.Narrative;
import org.hl7.fhir.r4.model.Reference;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.*;

@Service
@Slf4j
public class CompositionBundleProcessor {

    public List<Bundle.BundleEntryComponent> processBundleResource(
            List<Bundle.BundleEntryComponent> bundleEntries, String bundleId) {
        // Create the Composition resource
        Composition composition = createCompositionResource(bundleEntries, bundleId);

        // Add the Composition resource as the first entry
        Bundle.BundleEntryComponent compositionEntry = new Bundle.BundleEntryComponent()
                .setResource(composition)
                .setFullUrl(FULL_URL_BASE + "Composition/" + composition.getId());

        // Prepend the Composition entry to the existing entries
        return List.of(compositionEntry);
    }

    private Composition createCompositionResource(
            List<Bundle.BundleEntryComponent> bundleEntries, String bundleId) {
        Composition composition = new Composition();
        composition.setId(bundleId);

        // Add profile metadata
        composition.getMeta().addProfile(COMPOSITION_PROFILE_URL);

        // Set metadata for Composition
        composition.setStatus(Composition.CompositionStatus.FINAL);
        composition.setType(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(new Coding()
                        .setSystem(COMPOSITION_TYPE_SYSTEM)
                        .setCode(COMPOSITION_TYPE_CODE)
                        .setDisplay(COMPOSITION_TYPE_DISPLAY))
                .setText(COMPOSITION_TYPE_DISPLAY));
        composition.setTitle("Patient Summary as of " + LocalDate.now());
        composition.setDateElement(new org.hl7.fhir.r4.model.DateTimeType(LocalDate.now().toString()));
        composition.setConfidentiality(Composition.DocumentConfidentiality.N);

        // Add subject (Patient)
        bundleEntries.stream()
                .filter(entry -> "Patient".equals(entry.getResource().fhirType()))
                .findFirst()
                .ifPresentOrElse(patientEntry -> composition.setSubject(new Reference(patientEntry.getFullUrl())
                                .setDisplay(patientEntry.getResource().getIdElement().getValue())),
                        () -> log.warn("Patient resource is missing from the bundle."));

        // Add author (Practitioner)
        bundleEntries.stream()
                .filter(entry -> "Practitioner".equals(entry.getResource().fhirType()))
                .findFirst()
                .ifPresentOrElse(practitionerEntry -> composition.addAuthor(new Reference(practitionerEntry.getFullUrl())
                                .setDisplay(practitionerEntry.getResource().getIdElement().getValue())),
                        () -> log.warn("Practitioner resource is missing from the bundle."));

        // Add custodian (Organization)
        bundleEntries.stream()
                .filter(entry -> "Organization".equals(entry.getResource().fhirType()))
                .findFirst()
                .ifPresentOrElse(organizationEntry -> composition.setCustodian(new Reference(organizationEntry.getFullUrl())
                                .setDisplay(organizationEntry.getResource().getIdElement().getValue())),
                        () -> log.warn("Organization resource is missing from the bundle."));

        // Add sections dynamically based on resource types in the bundle
        addSections(composition, bundleEntries);

        return composition;
    }

    private void addSections(Composition composition, List<Bundle.BundleEntryComponent> bundleEntries) {
        addSectionForResourceType(composition, bundleEntries, "Condition", "Conditions", SECTION_CONDITION_CODE, SECTION_CONDITION_DISPLAY);
        addSectionForResourceType(composition, bundleEntries, "Procedure", "Procedures", SECTION_PROCEDURE_CODE, SECTION_PROCEDURE_DISPLAY);
        addSectionForResourceType(composition, bundleEntries, "MedicationStatement", "Medications", SECTION_MEDICATION_CODE, SECTION_MEDICATION_DISPLAY);
        addSectionForResourceType(composition, bundleEntries, "Immunization", "Immunizations", SECTION_IMMUNIZATION_CODE, SECTION_IMMUNIZATION_DISPLAY);
        addSectionForResourceType(composition, bundleEntries, "AllergyIntolerance", "Allergies & Intolerances", SECTION_ALLERGY_INTOLERANCE_CODE, SECTION_ALLERGY_INTOLERANCE_DISPLAY);
        addSectionForResourceType(composition, bundleEntries, "Observation", "Observations", OBSERVATION_SOCIAL_HISTORY_CODE, OBSERVATION_SOCIAL_HISTORY_DISPLAY);
        addSectionForResourceType(composition, bundleEntries, "Binary", "Patient Summary PDF", SECTION_BINARY_CODE, SECTION_BINARY_DISPLAY);
    }

    private void addSectionForResourceType(
            Composition composition, List<Bundle.BundleEntryComponent> bundleEntries,
            String resourceType, String title, String code, String display) {
        List<Reference> references = bundleEntries.stream()
                .filter(entry -> resourceType.equals(entry.getResource().fhirType()))
                .map(entry -> new Reference(entry.getFullUrl()))
                .collect(Collectors.toList());

        if (!references.isEmpty()) {
            Composition.SectionComponent section = createSection(title, code, display);
            section.setEntry(references);

            // Escape the title to ensure XHTML compliance
            String escapedTitle = StringEscapeUtils.escapeHtml4(title);

            // Generate valid XHTML for the narrative
            Narrative narrative = new Narrative();
            narrative.setStatus(Narrative.NarrativeStatus.GENERATED);
            narrative.setDivAsString(
                    "<div xmlns=\"http://www.w3.org/1999/xhtml\">" +
                            "Summary for " + escapedTitle + " section." +
                            "</div>"
            );
            section.setText(narrative);

            composition.addSection(section);
        }
    }

    private Composition.SectionComponent createSection(String title, String code, String display) {
        Composition.SectionComponent section = new Composition.SectionComponent();
        section.setTitle(title);
        section.setCode(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(
                new Coding(COMPOSITION_TYPE_SYSTEM, code, display)));
        return section;
    }
}
