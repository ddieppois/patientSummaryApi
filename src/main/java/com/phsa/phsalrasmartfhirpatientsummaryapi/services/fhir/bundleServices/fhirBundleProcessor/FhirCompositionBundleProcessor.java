package com.phsa.phsalrasmartfhirpatientsummaryapi.services.fhir.bundleServices.fhirBundleProcessor;

import org.hl7.fhir.r4.model.*;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class FhirCompositionBundleProcessor {

    public List<Bundle.BundleEntryComponent> processComposition(List<Bundle.BundleEntryComponent> bundleEntries, String patientId) {
        Composition composition = createComposition(bundleEntries, patientId);
        return List.of(createCompositionBundleEntry(composition));
    }

    private Composition createComposition(List<Bundle.BundleEntryComponent> bundleEntries, String patientId) {
        Composition composition = new Composition();

        // Add identifiers and metadata
        composition.setId("Composition-" + patientId);
        composition.setType(new CodeableConcept().addCoding(new Coding()
                .setSystem("http://loinc.org")
                .setCode("60591-5")
                .setDisplay("Patient Summary Document")));
        composition.setStatus(Composition.CompositionStatus.FINAL);
        composition.setSubject(new Reference("Patient/" + patientId));
        composition.setDate(new java.util.Date());
        composition.setTitle("Patient Summary");

        // Map bundle entries to Composition sections
        List<Composition.SectionComponent> sections = bundleEntries.stream()
                .map(entry -> new Composition.SectionComponent()
                        .setTitle(entry.getResource().getClass().getSimpleName())
                        .addEntry(new Reference(entry.getFullUrl())))
                .collect(Collectors.toList());

        composition.setSection(sections);

        return composition;
    }

    private Bundle.BundleEntryComponent createCompositionBundleEntry(Composition composition) {
        return new Bundle.BundleEntryComponent()
                .setResource(composition)
                .setFullUrl("urn:uuid:" + composition.getId());
    }
}
