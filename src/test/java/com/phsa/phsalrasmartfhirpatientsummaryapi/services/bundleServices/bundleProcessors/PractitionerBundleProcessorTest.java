package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.utils.TestDataHelper;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Practitioner;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Disabled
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
        summaryResponse.setPractitionerId("456");
        Practitioner mockPractitioner = new Practitioner();
        mockPractitioner.setId(summaryResponse.getPractitionerId());

        when(emrResourcesRequestService.getPractitionerResource(summaryResponse.getPractitionerId(), AUTH_HEADER))
                .thenReturn(mockPractitioner);

        // Act
        List<Bundle.BundleEntryComponent> bundleEntries = practitionerBundleProcessor.processBundleResource(summaryResponse, AUTH_HEADER);

        // Assert
        assertNotNull(bundleEntries);
        assertEquals(1, bundleEntries.size());

        Bundle.BundleEntryComponent bundleEntry = bundleEntries.get(0);
        assertEquals("https://apps-health.kai-oscar.com/kaiemr/api/fhir/r4/clinic/Practitioner/456", bundleEntry.getFullUrl());
        assertEquals(mockPractitioner, bundleEntry.getResource());
    }

    @Test
    void testProcessBundleResource_PractitionerNotFound() {
        // Arrange
        PatientSummaryResponse summaryResponse = TestDataHelper.createSamplePatientSummary();
        summaryResponse.setPractitionerId("456");

        when(emrResourcesRequestService.getPractitionerResource(summaryResponse.getPractitionerId(), AUTH_HEADER))
                .thenReturn(null);

        // Act
        List<Bundle.BundleEntryComponent> bundleEntries = practitionerBundleProcessor.processBundleResource(summaryResponse, AUTH_HEADER);

        // Assert
        assertNotNull(bundleEntries);
        assertEquals(1, bundleEntries.size());

        Bundle.BundleEntryComponent bundleEntry = bundleEntries.get(0);
        assertEquals("https://apps-health.kai-oscar.com/kaiemr/api/fhir/r4/clinic/Practitioner/456", bundleEntry.getFullUrl());
        assertNull(bundleEntry.getResource(), "Resource should be null when Practitioner not found");
    }

}
