package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ProblemData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.utils.TestDataHelper;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Condition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class ConditionsBundleProcessorTest {

    @Mock
    private EmrResourcesRequestService emrResourcesRequestService;

    @InjectMocks
    private ConditionsBundleProcessor conditionsBundleProcessor;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testProcessBundleResource_WithProblemDataWithNote() {
        // Arrange
        PatientSummaryResponse patientSummaryResponse = TestDataHelper.createSamplePatientSummary();
        when(emrResourcesRequestService.getConditionResource(anyString(), anyString())).thenReturn(new Condition());

        // Act
        List<Bundle.BundleEntryComponent> result = conditionsBundleProcessor.processBundleResource(patientSummaryResponse, "auth-token");

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());

        Condition condition = (Condition) result.get(0).getResource();
        assertEquals("active", condition.getClinicalStatus().getCoding().get(0).getCode());
        assertEquals(patientSummaryResponse.getProblemData().get(0).getNote(), condition.getNote().get(0).getText());
    }

    @Test
    void testProcessBundleResource_WithNewCondition() {
        // Arrange
        PatientSummaryResponse patientSummaryResponse = TestDataHelper.createSamplePatientSummary();
        ProblemData problemData = patientSummaryResponse.getProblemData().get(0);
        problemData.setConditionId(null);

        // Act
        List<Bundle.BundleEntryComponent> result = conditionsBundleProcessor.processBundleResource(patientSummaryResponse, "Bearer token");

        // Assert
        assertEquals(1, result.size());
        assertInstanceOf(Condition.class, result.get(0).getResource());

        Condition condition = (Condition) result.get(0).getResource();
        assertNotNull(condition);

        // Verify clinical status (assuming "active" is default as it wasn't specified)
        assertEquals("confirmed", condition.getVerificationStatus().getCodingFirstRep().getCode());
        assertEquals("Confirmed", condition.getVerificationStatus().getCodingFirstRep().getDisplay());
        assertEquals("http://terminology.hl7.org/CodeSystem/condition-ver-status", condition.getVerificationStatus().getCodingFirstRep().getSystem());

        // Verify category
        Coding categoryCoding = condition.getCategoryFirstRep().getCodingFirstRep();
        assertEquals("problem-list-item", categoryCoding.getCode());
        assertEquals("Problem List Item", categoryCoding.getDisplay());
        assertEquals("http://terminology.hl7.org/CodeSystem/condition-category", categoryCoding.getSystem());

        // Verify code (problem description)
        assertEquals(problemData.getProblem(), condition.getCode().getText());

        // Verify onset date
        if (problemData.getOnsetDate() != null) {
            assertEquals(problemData.getOnsetDate().toString(), condition.getOnsetDateTimeType().getValueAsString());
        }

        // Verify subject (patient reference)
        assertEquals("Patient/" + patientSummaryResponse.getPatientId(), condition.getSubject().getReference());
        assertEquals("John Doe", condition.getSubject().getDisplay());

        // Ensure no existing condition resource was fetched
        verify(emrResourcesRequestService, never()).getConditionResource(anyString(), anyString());
    }

    @Test
    void testProcessBundleResource_WithNullProblemDataList() {
        // Arrange
        PatientSummaryResponse patientSummaryResponse = new PatientSummaryResponse("12345");
        patientSummaryResponse.setProblemData(null);

        // Act
        List<Bundle.BundleEntryComponent> result = conditionsBundleProcessor.processBundleResource(patientSummaryResponse, "Bearer token");

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testProcessBundleResource_WithEmptyProblemDataList() {
        // Arrange
        PatientSummaryResponse patientSummaryResponse = new PatientSummaryResponse("12345");
        patientSummaryResponse.setProblemData(Collections.emptyList());

        // Act
        List<Bundle.BundleEntryComponent> result = conditionsBundleProcessor.processBundleResource(patientSummaryResponse, "Bearer token");

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

}
