package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ProcedureData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.utils.TestDataHelper;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Procedure;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProceduresBundleProcessorTest {

    private EmrResourcesRequestService emrResourcesRequestService;
    private ProceduresBundleProcessor proceduresBundleProcessor;
    private final String AUTH_HEADER = "Bearer token";

    @BeforeEach
    void setUp() {
        emrResourcesRequestService = mock(EmrResourcesRequestService.class);
        proceduresBundleProcessor = new ProceduresBundleProcessor(emrResourcesRequestService);
    }

    @Test
    void testProcessBundleResource_WithNewProcedure() {
        // Arrange
        PatientSummaryResponse summaryResponse = TestDataHelper.createSamplePatientSummary();
        ProcedureData procedureData = summaryResponse.getProcedureData().get(0);
        procedureData.setProcedureId(null);

        // Act
        List<Bundle.BundleEntryComponent> bundleEntries = proceduresBundleProcessor.processBundleResource(summaryResponse, AUTH_HEADER);

        // Assert
        assertNotNull(bundleEntries);
        assertEquals(1, bundleEntries.size());

        Procedure procedure = (Procedure) bundleEntries.get(0).getResource();
        assertEquals(procedureData.getProcedure(), procedure.getCode().getText());
        assertEquals(procedureData.getDatePerformed().toString(), procedure.getPerformedDateTimeType().getValueAsString());
        assertTrue(procedure.getNote().stream().anyMatch(note -> procedureData.getNote().equals(note.getText())));
    }

    @Test
    void testProcessBundleResource_WithExistingProcedure() {
        // Arrange
        PatientSummaryResponse summaryResponse = TestDataHelper.createSamplePatientSummary();
        ProcedureData procedureData = summaryResponse.getProcedureData().get(0);
        procedureData.setProcedureId("456");

        Procedure mockProcedure = new Procedure();
        mockProcedure.setId(procedureData.getProcedureId());
        when(emrResourcesRequestService.getProcedureResource(procedureData.getProcedureId(), AUTH_HEADER)).thenReturn(mockProcedure);

        // Act
        List<Bundle.BundleEntryComponent> bundleEntries = proceduresBundleProcessor.processBundleResource(summaryResponse, AUTH_HEADER);

        // Assert
        assertNotNull(bundleEntries);
        assertEquals(1, bundleEntries.size());

        Procedure procedure = (Procedure) bundleEntries.get(0).getResource();
        assertEquals(procedureData.getProcedureId(), procedure.getId());
        assertEquals(procedureData.getNote(), procedure.getNote().get(0).getText());
    }

    @Test
    void testProcessBundleResource_WithNullProcedureDataList() {
        // Arrange
        PatientSummaryResponse summaryResponse = TestDataHelper.createSamplePatientSummary();
        summaryResponse.setProcedureData(null); // No procedures

        // Act
        List<Bundle.BundleEntryComponent> bundleEntries = proceduresBundleProcessor.processBundleResource(summaryResponse, AUTH_HEADER);

        // Assert
        assertNotNull(bundleEntries);
        assertTrue(bundleEntries.isEmpty(), "Bundle entries should be empty when no procedures are provided");
    }

    @Test
    void testProcessBundleResource_WithEmptyProcedureDataList() {
        // Arrange
        PatientSummaryResponse summaryResponse = TestDataHelper.createSamplePatientSummary();
        summaryResponse.setProcedureData(List.of()); // Empty procedure list

        // Act
        List<Bundle.BundleEntryComponent> bundleEntries = proceduresBundleProcessor.processBundleResource(summaryResponse, AUTH_HEADER);

        // Assert
        assertNotNull(bundleEntries);
        assertTrue(bundleEntries.isEmpty(), "Bundle entries should be empty when procedure data list is empty");
    }
}
