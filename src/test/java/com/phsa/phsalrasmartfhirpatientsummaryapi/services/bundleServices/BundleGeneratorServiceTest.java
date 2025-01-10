//package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices;
//
//import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
//import com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors.*;
//import com.phsa.phsalrasmartfhirpatientsummaryapi.services.utils.TestDataHelper;
//import org.hl7.fhir.r4.model.Binary;
//import org.hl7.fhir.r4.model.Bundle;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.boot.test.mock.mockito.MockBean;
//
//import java.util.ArrayList;
//import java.util.Collections;
//import java.util.List;
//
//import static org.junit.jupiter.api.Assertions.assertTrue;
//import static org.mockito.ArgumentMatchers.*;
//import static org.mockito.Mockito.when;
//
//@SpringBootTest
//class BundleGeneratorServiceTest {
//
//    @MockBean
//    private AllergyIntoleranceBundleProcessor allergyIntoleranceBundleProcessor;
//
//    @MockBean
//    private CompositionBundleProcessor compositionBundleProcessor;
//
//    @MockBean
//    private ConditionsBundleProcessor conditionsBundleProcessor;
//
//    @MockBean
//    private MedicationStatementBundleProcessor medicationStatementBundleProcessor;
//
//    @MockBean
//    private PatientBundleProcessor patientBundleProcessor;
//
//    @MockBean
//    private PractitionerBundleProcessor practitionerBundleProcessor;
//
//    @MockBean
//    private ObservationBundleProcessor observationBundleProcessor;
//
//    @MockBean
//    private OrganizationBundleProcessor organizationBundleProcessor;
//
//    @MockBean
//    private ProceduresBundleProcessor proceduresBundleProcessor;
//
//    @MockBean
//    private ImmunizationBundleProcessor immunizationBundleProcessor;
//
//    @MockBean
//    private BinaryBundleProcessor binaryBundleProcessor;
//
//    @Autowired
//    private BundleGeneratorService bundleGeneratorService;
//
//    private PatientSummaryResponse patientSummaryResponse;
//    private static final String AUTHORIZATION_HEADER = "Bearer token";
//
//    @BeforeEach
//    void setUp() {
//        patientSummaryResponse = TestDataHelper.createSamplePatientSummary();
//
//        // Mock processors to return entries with expected FullUrls
//        when(patientBundleProcessor.processBundleResource(any(PatientSummaryResponse.class), eq(AUTHORIZATION_HEADER)))
//                .thenReturn(Collections.singletonList(createEntryWithFullUrl("Patient/12345")));
//        when(practitionerBundleProcessor.processBundleResource(any(PatientSummaryResponse.class), eq(AUTHORIZATION_HEADER)))
//                .thenReturn(Collections.singletonList(createEntryWithFullUrl("Practitioner/456")));
//        when(organizationBundleProcessor.processBundleResource(any(PatientSummaryResponse.class), eq(AUTHORIZATION_HEADER)))
//                .thenReturn(Collections.singletonList(createEntryWithFullUrl("Organization/789")));
//        when(observationBundleProcessor.processBundleResource(any(PatientSummaryResponse.class), eq(AUTHORIZATION_HEADER)))
//                .thenReturn(Collections.singletonList(createEntryWithFullUrl("Observation/012")));
//        when(conditionsBundleProcessor.processBundleResource(any(PatientSummaryResponse.class), eq(AUTHORIZATION_HEADER)))
//                .thenReturn(Collections.singletonList(createEntryWithFullUrl("Condition/789")));
//        when(proceduresBundleProcessor.processBundleResource(any(PatientSummaryResponse.class), eq(AUTHORIZATION_HEADER)))
//                .thenReturn(Collections.singletonList(createEntryWithFullUrl("Procedure/101")));
//        when(medicationStatementBundleProcessor.processBundleResource(any(PatientSummaryResponse.class), eq(AUTHORIZATION_HEADER)))
//                .thenReturn(Collections.singletonList(createEntryWithFullUrl("MedicationStatement/202")));
//        when(allergyIntoleranceBundleProcessor.processBundleResource(any(PatientSummaryResponse.class), eq(AUTHORIZATION_HEADER)))
//                .thenReturn(Collections.singletonList(createEntryWithFullUrl("AllergyIntolerance/303")));
//        when(immunizationBundleProcessor.processBundleResource(any(PatientSummaryResponse.class), eq(AUTHORIZATION_HEADER)))
//                .thenReturn(Collections.singletonList(createEntryWithFullUrl("Immunization/404")));
//
//        // Mock BinaryBundleProcessor to return a Binary resource
//        Binary mockBinary = new Binary();
//        mockBinary.setId("Binary-PatientSummaryPDF-12345");
//        mockBinary.setContentType("application/pdf");
//        mockBinary.setData("Mock PDF Data".getBytes());
//        when(binaryBundleProcessor.processBundleResource(any(PatientSummaryResponse.class), eq(null)))
//                .thenReturn(mockBinary);
//
//        // Mock composition processor to prepend Composition entry
//        when(compositionBundleProcessor.processBundleResource(any(List.class), anyString()))
//                .thenAnswer(invocation -> {
//                    List<Bundle.BundleEntryComponent> entries = invocation.getArgument(0);
//                    List<Bundle.BundleEntryComponent> updatedEntries = new ArrayList<>(entries);
//                    updatedEntries.add(0, createEntryWithFullUrl("https://apps-health.kai-oscar.com/kaiemr/api/fhir/r4/Composition/PatientSummary-12345-Bundle"));
//                    return updatedEntries;
//                });
//    }
//
//    @Test
//    void testGenerateFhirBundle() {
//        // Act
//        String fhirBundleJson = bundleGeneratorService.generateFhirBundle(patientSummaryResponse, AUTHORIZATION_HEADER, AUTHORIZATION_HEADER);
//
//        // Assert the JSON contains all expected resource URLs
//        List<String> expectedUrls = List.of(
//                "https://apps-health.kai-oscar.com/kaiemr/api/fhir/r4/Composition/PatientSummary-12345-Bundle",
//                "Patient/12345",
//                "Practitioner/456",
//                "Organization/789",
//                "Observation/012",
//                "Condition/789",
//                "Procedure/101",
//                "MedicationStatement/202",
//                "AllergyIntolerance/303",
//                "Immunization/404",
//                "Binary-PatientSummaryPDF-12345" // Validate Binary ID
//        );
//
//        // Verify presence of all URLs in the JSON
//        expectedUrls.forEach(url -> assertTrue(fhirBundleJson.contains(url), "Expected URL not found in JSON: " + url));
//    }
//
//    private Bundle.BundleEntryComponent createEntryWithFullUrl(String fullUrl) {
//        return new Bundle.BundleEntryComponent().setFullUrl(fullUrl);
//    }
//}
