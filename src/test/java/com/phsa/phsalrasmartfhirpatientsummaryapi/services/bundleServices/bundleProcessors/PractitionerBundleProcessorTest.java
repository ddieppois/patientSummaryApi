package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.PractitionerData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ValueSetData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.utils.TestDataHelper;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Practitioner;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PractitionerBundleProcessorTest {

    private EmrResourcesRequestService emrResourcesRequestService;
    private PractitionerBundleProcessor practitionerBundleProcessor;
    private final String AUTH_HEADER = "Bearer token";

    @BeforeEach
    void setUp() {
        emrResourcesRequestService = mock(EmrResourcesRequestService.class);
        practitionerBundleProcessor = new PractitionerBundleProcessor(emrResourcesRequestService);
    }

    @Test
    void testProcessBundleResource_WithValidData() {
        // Arrange
        PatientSummaryResponse summaryResponse = TestDataHelper.createSamplePatientSummary();
        PractitionerData practitionerData = new PractitionerData();
        practitionerData.setPractitionerId("456");
        practitionerData.setFirstName("John");
        practitionerData.setLastName("Doe");
        practitionerData.setMsp("12345");
        practitionerData.setPhone("123-456-7890");
        practitionerData.setAlternatePhone("987-654-3210");
        practitionerData.setFax("123-123-1234");

        ValueSetData qualification = new ValueSetData();
        qualification.setSystem("http://hl7.org/fhir/qualification");
        qualification.setCode("MD");
        qualification.setDisplay("Medical Doctor");
        practitionerData.setQualification(qualification);

        summaryResponse.setPractitionerData(practitionerData);

        // Act
        List<Bundle.BundleEntryComponent> bundleEntries = practitionerBundleProcessor.processBundleResource(summaryResponse, AUTH_HEADER);

        // Assert
        assertNotNull(bundleEntries);
        assertEquals(1, bundleEntries.size());

        Bundle.BundleEntryComponent bundleEntry = bundleEntries.get(0);
        Practitioner practitioner = (Practitioner) bundleEntry.getResource();

        assertNotNull(practitioner);
        assertEquals("456", practitioner.getId());
        assertEquals("John", practitioner.getNameFirstRep().getGivenAsSingleString());
        assertEquals("Doe", practitioner.getNameFirstRep().getFamily());
        assertEquals("12345", practitioner.getIdentifierFirstRep().getValue());
        assertEquals("123-456-7890", practitioner.getTelecom().get(0).getValue());
        assertEquals("987-654-3210", practitioner.getTelecom().get(1).getValue());
        assertEquals("123-123-1234", practitioner.getTelecom().get(2).getValue());
        assertEquals("MD", practitioner.getQualificationFirstRep().getCode().getCodingFirstRep().getCode());
        assertEquals("Medical Doctor", practitioner.getQualificationFirstRep().getCode().getCodingFirstRep().getDisplay());
    }

    @Test
    void testProcessBundleResource_NoPractitionerData() {
        // Arrange
        PatientSummaryResponse summaryResponse = TestDataHelper.createSamplePatientSummary();
        summaryResponse.setPractitionerData(null);

        // Act
        List<Bundle.BundleEntryComponent> bundleEntries = practitionerBundleProcessor.processBundleResource(summaryResponse, AUTH_HEADER);

        // Assert
        assertNotNull(bundleEntries);
        assertTrue(bundleEntries.isEmpty());
    }
}
