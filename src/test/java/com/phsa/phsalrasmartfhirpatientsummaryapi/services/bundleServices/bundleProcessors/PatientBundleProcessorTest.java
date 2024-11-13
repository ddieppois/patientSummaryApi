package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.PatientDemographicData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.utils.TestDataHelper;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.Patient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PatientBundleProcessorTest {

    private EmrResourcesRequestService emrResourcesRequestService;
    private PatientBundleProcessor patientBundleProcessor;
    private final String AUTH_HEADER = "Bearer token";

    @BeforeEach
    void setUp() {
        emrResourcesRequestService = mock(EmrResourcesRequestService.class);
        patientBundleProcessor = new PatientBundleProcessor(emrResourcesRequestService);
    }

    @Test
    void testProcessBundleResource_WithValidData() {
        // Arrange
        PatientSummaryResponse summaryResponse = TestDataHelper.createSamplePatientSummary();
        PatientDemographicData demographicData = summaryResponse.getPatientDemographicData();
        demographicData.setPatientId("123");
        Patient mockPatient = new Patient();
        mockPatient.setId(demographicData.getPatientId());

        when(emrResourcesRequestService.getPatientResource(demographicData.getPatientId(), AUTH_HEADER))
                .thenReturn(mockPatient);

        // Act
        List<Bundle.BundleEntryComponent> bundleEntries = patientBundleProcessor.processBundleResource(summaryResponse, AUTH_HEADER);

        // Assert
        assertNotNull(bundleEntries);
        assertEquals(1, bundleEntries.size());

        Patient processedPatient = (Patient) bundleEntries.get(0).getResource();
        assertEquals(demographicData.getPatientId(), processedPatient.getId());

        // Verify Gender Identity Extension
//        Extension genderExtension = processedPatient.getExtensionByUrl("http://hl7.org/fhir/StructureDefinition/individual-genderIdentity");
//        assertNotNull(genderExtension);
//        assertTrue(genderExtension.hasExtension("value"));
//        Extension valueExtension = genderExtension.getExtensionByUrl("value");
//        assertNotNull(valueExtension);
//        assertEquals("Male gender identity", ((org.hl7.fhir.r4.model.CodeableConcept) valueExtension.getValue()).getCodingFirstRep().getDisplay());

        // Verify Telecom Information
        assertTelecomExists(processedPatient.getTelecom(), ContactPoint.ContactPointSystem.PHONE, ContactPoint.ContactPointUse.HOME, demographicData.getHomePhone());
        assertTelecomExists(processedPatient.getTelecom(), ContactPoint.ContactPointSystem.PHONE, ContactPoint.ContactPointUse.MOBILE, demographicData.getCellPhone());
        assertTelecomExists(processedPatient.getTelecom(), ContactPoint.ContactPointSystem.EMAIL, ContactPoint.ContactPointUse.HOME, demographicData.getEmail());

        // Verify Full URL
        assertEquals("https://apps-health.kai-oscar.com/kaiemr/api/fhir/r4/clinic/Patient/123", bundleEntries.get(0).getFullUrl());
    }

    @Test
    void testProcessBundleResource_WithNoTelecomData() {
        // Arrange
        PatientSummaryResponse summaryResponse = TestDataHelper.createSamplePatientSummary();
        summaryResponse.getPatientDemographicData().setCellPhone(null);
        summaryResponse.getPatientDemographicData().setHomePhone(null);
        summaryResponse.getPatientDemographicData().setEmail(null);

        Patient mockPatient = new Patient();
        mockPatient.setId(summaryResponse.getPatientDemographicData().getPatientId());

        when(emrResourcesRequestService.getPatientResource(summaryResponse.getPatientDemographicData().getPatientId(), AUTH_HEADER))
                .thenReturn(mockPatient);

        // Act
        List<Bundle.BundleEntryComponent> bundleEntries = patientBundleProcessor.processBundleResource(summaryResponse, AUTH_HEADER);

        // Assert
        Patient processedPatient = (Patient) bundleEntries.get(0).getResource();
        assertTrue(processedPatient.getTelecom().isEmpty(), "Telecom list should be empty when no data is provided");
    }

    @Test
    void testProcessBundleResource_WithNullPatientDemographicData() {
        // Arrange
        PatientSummaryResponse summaryResponse = new PatientSummaryResponse();
        summaryResponse.setPatientDemographicData(null);

        // Act
        List<Bundle.BundleEntryComponent> bundleEntries = patientBundleProcessor.processBundleResource(summaryResponse, AUTH_HEADER);

        // Assert
        assertTrue(bundleEntries.isEmpty(), "Bundle entries should be empty when PatientDemographicData is null");
    }

    // Helper method to verify telecom data
    private void assertTelecomExists(List<ContactPoint> telecomList, ContactPoint.ContactPointSystem system, ContactPoint.ContactPointUse use, String value) {
        assertTrue(telecomList.stream()
                        .anyMatch(telecom -> system.equals(telecom.getSystem())
                                && use.equals(telecom.getUse())
                                && value.equals(telecom.getValue())),
                "Expected telecom entry not found for " + system.toCode() + ", " + use + ", " + value);
    }
}
