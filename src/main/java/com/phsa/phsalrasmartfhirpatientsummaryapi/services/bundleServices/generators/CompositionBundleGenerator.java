package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.generators;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.AdditionalNoteBundleSection;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.text.StringEscapeUtils;
import org.hl7.fhir.r4.model.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.*;

@Service
@Slf4j
public class CompositionBundleGenerator {

    @Value("${emr.fhir.server.base.url}")
    protected String FULL_URL_BASE;

    public List<Bundle.BundleEntryComponent> processBundleResource(
            List<Bundle.BundleEntryComponent> bundleEntries,
            AdditionalNoteBundleSection additionalNoteBundleSection,
            String bundleId) {
        // Create the Composition resource
        Composition composition = createCompositionResource(bundleEntries, bundleId, additionalNoteBundleSection);

        Bundle.BundleEntryComponent compositionEntry = new Bundle.BundleEntryComponent()
                .setResource(composition)
                .setFullUrl(FULL_URL_BASE + "Composition/" + composition.getId());

        return List.of(compositionEntry);
    }

    private Composition createCompositionResource(
            List<Bundle.BundleEntryComponent> bundleEntries, String bundleId, AdditionalNoteBundleSection additionalNoteBundleSection) {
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
        composition.setText(createNarrative("Patient Summary as of " + LocalDate.now()));
        composition.setIdentifier(new Identifier()
                .setSystem(COMPOSITION_IDENTIFIER_SYSTEM)
                .setValue(bundleId));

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
        addSections(composition, bundleEntries, additionalNoteBundleSection);

        return composition;
    }

    private void addSections(Composition composition, List<Bundle.BundleEntryComponent> bundleEntries, AdditionalNoteBundleSection additionalNoteBundleSection) {
        addSectionForResourceType(composition, bundleEntries, "MedicationStatement", "Medications", SECTION_MEDICATION_CODE);
        addSectionForResourceType(composition, bundleEntries, "AllergyIntolerance", "Allergies and Intolerances", SECTION_ALLERGY_INTOLERANCE_CODE);
        addSectionForResourceType(composition, bundleEntries, "Condition", "Active Problems", SECTION_CONDITION_CODE);
        addSectionForResourceType(composition, bundleEntries, "Procedure", "History of Procedures", SECTION_PROCEDURE_CODE);
        addSectionForResourceType(composition, bundleEntries, "Immunization", "Immunizations", SECTION_IMMUNIZATION_CODE);
        addSectionForResourceType(composition, bundleEntries, "Observation", "Social History", SECTION_SOCIAL_HISTORY_CODE);
        addSection(composition, "Family History", SECTION_FAMILY_HISTORY_CODE, additionalNoteBundleSection.getFamilyHistoryNote());
        addSection(composition, "Advanced Directives", SECTION_ADVANCED_DIRECTIVES_CODE, additionalNoteBundleSection.getAdvancedDirectivesNote());
    }

    private void addSectionForResourceType(
            Composition composition, List<Bundle.BundleEntryComponent> bundleEntries,
            String resourceType, String title, String code) {
        List<Reference> references = bundleEntries.stream()
                .filter(entry -> resourceType.equals(entry.getResource().fhirType()))
                .map(entry -> new Reference(entry.getFullUrl()))
                .collect(Collectors.toList());

        Composition.SectionComponent section = createSection(title, code);

        if (!references.isEmpty()) {
            section.setEntry(references);
            section.setText(createNarrative("Summary for " + title + " section."));
        } else {
            section.setText(createNarrative("No " + title + " information available."));
            section.setEmptyReason(new CodeableConcept()
                    .addCoding(new Coding()
                            .setSystem("http://terminology.hl7.org/CodeSystem/list-empty-reason")
                            .setCode("unavailable")
                            .setDisplay("Unavailable")));
        }

        composition.addSection(section);
    }

    private void addSection(Composition composition, String title, String code, String note) {
        Composition.SectionComponent section = createSection(title, code);

        if (note == null || note.isBlank()) {
            section.setText(createNarrative("No " + title + " information available."));
            section.setEmptyReason(new CodeableConcept()
                    .addCoding(new Coding()
                            .setSystem("http://terminology.hl7.org/CodeSystem/list-empty-reason")
                            .setCode("unavailable")
                            .setDisplay("Unavailable")));
        } else {
            String escapedNote = StringEscapeUtils.escapeHtml4(note);
            Narrative narrative = new Narrative();
            narrative.setStatus(Narrative.NarrativeStatus.GENERATED);
            narrative.setDivAsString(
                    "<div xmlns=\"http://www.w3.org/1999/xhtml\">" +
                            "<p>" + escapedNote + "</p>" +
                            "</div>"
            );
            section.setText(narrative);
        }
        composition.addSection(section);
    }

    private Composition.SectionComponent createSection(String title, String code) {
        Composition.SectionComponent section = new Composition.SectionComponent();
        section.setTitle(title);
        section.setCode(new org.hl7.fhir.r4.model.CodeableConcept().addCoding(
                new Coding(COMPOSITION_TYPE_SYSTEM, code, null))); // Display removed for now
        return section;
    }

    private Narrative createNarrative(String text) {
        Narrative narrative = new Narrative();
        narrative.setStatus(Narrative.NarrativeStatus.GENERATED);
        narrative.setDivAsString(
                "<div xmlns=\"http://www.w3.org/1999/xhtml\">" + text + "</div>"
        );
        return narrative;
    }
}
