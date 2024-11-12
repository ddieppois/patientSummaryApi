package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors.*;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.utils.TestDataHelper;
import org.hl7.fhir.r4.model.Bundle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@SpringBootTest
class BundleGeneratorServiceTest {

    @MockBean
    private AllergyIntoleranceBundleProcessor allergyIntoleranceBundleProcessor;

    @MockBean
    private CompositionBundleProcessor compositionBundleProcessor;

    @MockBean
    private ConditionsBundleProcessor conditionsBundleProcessor;

    @MockBean
    private MedicationStatementBundleProcessor medicationStatementBundleProcessor;

    @MockBean
    private PatientBundleProcessor patientBundleProcessor;

    @MockBean
    private PractitionerBundleProcessor practitionerBundleProcessor;

    @MockBean
    private ProceduresBundleProcessor proceduresBundleProcessor;

    @MockBean
    private ImmunizationBundleProcessor immunizationBundleProcessor;

    @Autowired
    private BundleGeneratorService bundleGeneratorService;

    private PatientSummaryResponse patientSummaryResponse;
    private static final String AUTHORIZATION_HEADER = "Bearer token";

    @BeforeEach
    void setUp() {
        patientSummaryResponse = TestDataHelper.createSamplePatientSummary();

        // Mock each processor to return specific BundleEntryComponents with expected URLs
        when(compositionBundleProcessor.processBundleResource(any(PatientSummaryResponse.class), eq(AUTHORIZATION_HEADER)))
                .thenReturn(Collections.singletonList(new Bundle.BundleEntryComponent().setFullUrl("Composition")));
        when(patientBundleProcessor.processBundleResource(any(PatientSummaryResponse.class), eq(AUTHORIZATION_HEADER)))
                .thenReturn(Collections.singletonList(new Bundle.BundleEntryComponent().setFullUrl("Patient")));
        when(practitionerBundleProcessor.processBundleResource(any(PatientSummaryResponse.class), eq(AUTHORIZATION_HEADER)))
                .thenReturn(Collections.singletonList(new Bundle.BundleEntryComponent().setFullUrl("Practitioner")));
        when(conditionsBundleProcessor.processBundleResource(any(PatientSummaryResponse.class), eq(AUTHORIZATION_HEADER)))
                .thenReturn(Collections.singletonList(new Bundle.BundleEntryComponent().setFullUrl("Condition")));
        when(proceduresBundleProcessor.processBundleResource(any(PatientSummaryResponse.class), eq(AUTHORIZATION_HEADER)))
                .thenReturn(Collections.singletonList(new Bundle.BundleEntryComponent().setFullUrl("Procedure")));
        when(medicationStatementBundleProcessor.processBundleResource(any(PatientSummaryResponse.class), eq(AUTHORIZATION_HEADER)))
                .thenReturn(Collections.singletonList(new Bundle.BundleEntryComponent().setFullUrl("MedicationStatement")));
        when(allergyIntoleranceBundleProcessor.processBundleResource(any(PatientSummaryResponse.class), eq(AUTHORIZATION_HEADER)))
                .thenReturn(Collections.singletonList(new Bundle.BundleEntryComponent().setFullUrl("AllergyIntolerance")));
        when(immunizationBundleProcessor.processBundleResource(any(PatientSummaryResponse.class), eq(AUTHORIZATION_HEADER)))
                .thenReturn(Collections.singletonList(new Bundle.BundleEntryComponent().setFullUrl("Immunization")));
    }

    @Test
    void testGenerateFhirBundle() {
        // Act
        String fhirBundleJson = bundleGeneratorService.generateFhirBundle(patientSummaryResponse, AUTHORIZATION_HEADER, AUTHORIZATION_HEADER);

        // Assert the JSON contains the expected URLs directly
        List<String> expectedUrls = List.of(
                "Composition",
                "Patient",
                "Practitioner",
                "Condition",
                "Procedure",
                "MedicationStatement",
                "AllergyIntolerance",
                "Immunization"
        );

        // Verify each expected URL is present in the JSON string
        expectedUrls.forEach(url -> assertTrue(fhirBundleJson.contains(url), "Expected URL not found in JSON: " + url));
    }
}
