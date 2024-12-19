package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.services.utils.TestDataHelper;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Composition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.*;
import static org.junit.jupiter.api.Assertions.*;

class CompositionBundleProcessorTest {

    private CompositionBundleProcessor compositionBundleProcessor;

    @BeforeEach
    void setUp() {
        compositionBundleProcessor = new CompositionBundleProcessor();
    }

    @Test
    void testProcessBundleResource() {
        // Arrange
        List<Bundle.BundleEntryComponent> sampleEntries = TestDataHelper.createSampleBundleEntries();

        // Act
        List<Bundle.BundleEntryComponent> updatedEntries = compositionBundleProcessor.processBundleResource(sampleEntries, "PatientSummary-12345");

        // Assert
        assertNotNull(updatedEntries);
        assertEquals(sampleEntries.size() + 1, updatedEntries.size(), "The updated entries should include the Composition entry and existing entries.");

        // Validate the Composition resource
        Bundle.BundleEntryComponent compositionEntry = updatedEntries.get(0);
        assertNotNull(compositionEntry.getResource());
        assertTrue(compositionEntry.getResource() instanceof Composition);

        Composition composition = (Composition) compositionEntry.getResource();
        assertNotNull(composition);

        // Verify meta, status, type, subject, author, date, title, confidentiality
        assertEquals(COMPOSITION_PROFILE_URL, composition.getMeta().getProfile().get(0).getValue());
        assertEquals(Composition.CompositionStatus.FINAL, composition.getStatus());
        assertEquals(COMPOSITION_TYPE_DISPLAY, composition.getType().getText());
        assertEquals(COMPOSITION_TYPE_CODE, composition.getType().getCodingFirstRep().getCode());
        assertEquals("PatientSummary-12345", composition.getId());
        assertEquals("Patient Summary as of " + LocalDate.now(), composition.getTitle());
        assertEquals(Composition.DocumentConfidentiality.N, composition.getConfidentiality());

        // Validate sections
        validateSection(composition.getSection().get(0), "Conditions", SECTION_CONDITION_CODE, "Condition/789");
        validateSection(composition.getSection().get(1), "Procedures", SECTION_PROCEDURE_CODE, "Procedure/101");
        validateSection(composition.getSection().get(2), "Medications", SECTION_MEDICATION_CODE, "MedicationStatement/202");
        validateSection(composition.getSection().get(3), "Immunizations", SECTION_IMMUNIZATION_CODE, "Immunization/404");
        validateSection(composition.getSection().get(4), "Allergies & Intolerances", SECTION_ALLERGY_INTOLERANCE_CODE, "AllergyIntolerance/303");
        validateSection(composition.getSection().get(5), "Observations", OBSERVATION_SOCIAL_HISTORY_CODE, "Observation/707");
        validateSection(composition.getSection().get(6), "Patient Summary PDF", SECTION_BINARY_CODE, "Binary/505");
    }

    private void validateSection(Composition.SectionComponent section, String title, String code, String expectedReference) {
        assertNotNull(section);
        assertEquals(title, section.getTitle());
        assertEquals(code, section.getCode().getCodingFirstRep().getCode());
        assertFalse(section.getEntry().isEmpty());
        assertEquals(expectedReference, section.getEntryFirstRep().getReference());
    }
}
