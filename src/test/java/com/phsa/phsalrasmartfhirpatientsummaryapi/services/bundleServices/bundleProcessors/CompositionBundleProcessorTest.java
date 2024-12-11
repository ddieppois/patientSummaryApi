package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.services.utils.TestDataHelper;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Composition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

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
        assertEquals(sampleEntries.size() + 1, updatedEntries.size()); // Composition added to the list

        // Validate the Composition resource
        Bundle.BundleEntryComponent compositionEntry = updatedEntries.get(0);
        assertNotNull(compositionEntry.getResource());
        assertTrue(compositionEntry.getResource() instanceof Composition);

        Composition composition = (Composition) compositionEntry.getResource();
        assertNotNull(composition);

        // Verify meta, status, type, subject, author, date, title, confidentiality
        assertEquals("http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/composition-ca-ps", composition.getMeta().getProfile().get(0).getValue());
        assertEquals(Composition.CompositionStatus.FINAL, composition.getStatus());
        assertEquals("Patient summary Document", composition.getType().getText());
        assertEquals("60591-5", composition.getType().getCodingFirstRep().getCode());
        assertEquals("Patient/12345", composition.getSubject().getReference());
        assertEquals("12345", composition.getSubject().getDisplay());
        assertEquals("Practitioner/456", composition.getAuthorFirstRep().getReference());
        assertEquals("456", composition.getAuthorFirstRep().getDisplay());
        assertEquals(LocalDate.now().toString(), composition.getDateElement().getValueAsString());
        assertEquals("Patient Summary as of " + LocalDate.now(), composition.getTitle());
        assertEquals(Composition.DocumentConfidentiality.N, composition.getConfidentiality());

        // Validate sections
        validateSection(composition.getSection().get(0), "Conditions", "11348-0", "Condition/789");
        validateSection(composition.getSection().get(1), "Procedures", "47519-4", "Procedure/101");
        validateSection(composition.getSection().get(2), "Medications", "10160-0", "MedicationStatement/202");
        validateSection(composition.getSection().get(3), "Immunizations", "11369-6", "Immunization/404");
        validateSection(composition.getSection().get(4), "Allergies & Intolerances", "48765-2", "AllergyIntolerance/303");

        // Validate Binary (PDF) section
        validateSection(composition.getSection().get(5), "Patient Summary PDF", "60591-5", "Binary/505");
    }

    private void validateSection(Composition.SectionComponent section, String title, String code, String expectedReference) {
        assertNotNull(section);
        assertEquals(title, section.getTitle());
        assertEquals(code, section.getCode().getCodingFirstRep().getCode());
        assertFalse(section.getEntry().isEmpty());
        assertEquals(expectedReference, section.getEntryFirstRep().getReference());
    }
}
