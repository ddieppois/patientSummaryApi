package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.utils.TestDataHelper;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Composition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

class CompositionBundleProcessorTest {

    private CompositionBundleProcessor compositionBundleProcessor;
    private PatientSummaryResponse patientSummaryResponse;

    @BeforeEach
    void setUp() {
        EmrResourcesRequestService emrResourcesRequestService = mock(EmrResourcesRequestService.class);
        compositionBundleProcessor = new CompositionBundleProcessor(emrResourcesRequestService);
        patientSummaryResponse = TestDataHelper.createSamplePatientSummary();
    }

    @Test
    void testProcessBundleResource() {
        // Act
        List<Bundle.BundleEntryComponent> bundleEntries = compositionBundleProcessor.processBundleResource(patientSummaryResponse, "Bearer testToken");

        // Assert
        assertNotNull(bundleEntries);
        assertEquals(1, bundleEntries.size());

        Composition composition = (Composition) bundleEntries.get(0).getResource();
        assertNotNull(composition);

        // Verify meta, status, type, subject, author, date, title, confidentiality
        assertEquals("http://fhir.infoway-inforoute.ca/io/psca/StructureDefinition/composition-ca-ps", composition.getMeta().getProfile().get(0).getValue());
        assertEquals(Composition.CompositionStatus.FINAL, composition.getStatus());
        assertEquals("Patient summary Document", composition.getType().getText());
        assertEquals("60591-5", composition.getType().getCodingFirstRep().getCode());
        assertEquals("Patient/12345", composition.getSubject().getReference());
        assertEquals("John Doe", composition.getSubject().getDisplay());
        assertEquals("Practitioner/456", composition.getAuthorFirstRep().getReference());
        assertEquals("Dr. Alice Smith", composition.getAuthorFirstRep().getDisplay());
        assertEquals(LocalDate.now().toString(), composition.getDateElement().getValueAsString());
        assertEquals("Patient Summary as of " + LocalDate.now(), composition.getTitle());
        assertEquals(Composition.DocumentConfidentiality.N, composition.getConfidentiality());

        // Verify sections for Conditions, Procedures, Medications, and Allergies
        Composition.SectionComponent conditionsSection = composition.getSection().get(0);
        assertEquals("Conditions", conditionsSection.getTitle());
        assertEquals("11348-0", conditionsSection.getCode().getCodingFirstRep().getCode());
        assertEquals("Condition/789", conditionsSection.getEntryFirstRep().getReference());
        assertEquals("Hypertension", conditionsSection.getEntryFirstRep().getDisplay());

        Composition.SectionComponent proceduresSection = composition.getSection().get(1);
        assertEquals("Procedures", proceduresSection.getTitle());
        assertEquals("47519-4", proceduresSection.getCode().getCodingFirstRep().getCode());
        assertEquals("Procedure/101", proceduresSection.getEntryFirstRep().getReference());
        assertEquals("Appendectomy", proceduresSection.getEntryFirstRep().getDisplay());

        Composition.SectionComponent medicationsSection = composition.getSection().get(2);
        assertEquals("Medications", medicationsSection.getTitle());
        assertEquals("10160-0", medicationsSection.getCode().getCodingFirstRep().getCode());
        assertEquals("MedicationStatement/202", medicationsSection.getEntryFirstRep().getReference());
        assertEquals("Ibuprofen", medicationsSection.getEntryFirstRep().getDisplay());

//        Composition.SectionComponent allergiesSection = composition.getSection().get(3);
//        assertEquals("Allergies & Intolerances", allergiesSection.getTitle());
//        assertEquals("48765-2", allergiesSection.getCode().getCodingFirstRep().getCode());
//        assertEquals("AllergyIntolerance/303", allergiesSection.getEntryFirstRep().getReference());
//        assertEquals("Peanuts", allergiesSection.getEntryFirstRep().getDisplay());
    }
}
