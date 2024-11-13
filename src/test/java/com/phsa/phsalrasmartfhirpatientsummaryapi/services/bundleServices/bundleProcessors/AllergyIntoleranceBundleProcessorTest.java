package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.AllergiesIntoleranceData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import org.hl7.fhir.r4.model.AllergyIntolerance;
import org.hl7.fhir.r4.model.Bundle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.SNOMED_INFO_SCT_SYSTEM;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class AllergyIntoleranceBundleProcessorTest {

    @Mock
    private EmrResourcesRequestService emrResourcesRequestService;

    @InjectMocks
    private AllergyIntoleranceBundleProcessor allergyIntoleranceBundleProcessor;

    private PatientSummaryResponse patientSummaryResponse;
    private final String patientId = "12345";
    private final String patientFullName = "John Doe";
    private final String authorizationHeader = "Bearer test-token";

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        patientSummaryResponse = new PatientSummaryResponse();
        patientSummaryResponse.setPatientId(patientId);
        patientSummaryResponse.setPatientFullName(patientFullName);
    }

    @Test
    void testProcessBundleResource_WithExistingAllergyIntolerance() {
        // Arrange
        AllergiesIntoleranceData allergyData = new AllergiesIntoleranceData();
        allergyData.setId("allergy-123");
        allergyData.setReaction("Anaphylaxis");

        List<AllergiesIntoleranceData> allergyDataList = new ArrayList<>();
        allergyDataList.add(allergyData);
        patientSummaryResponse.setAllergiesIntoleranceData(allergyDataList);

        AllergyIntolerance mockAllergyIntolerance = new AllergyIntolerance();
        mockAllergyIntolerance.setId("allergy-123");
        mockAllergyIntolerance.addReaction()
                .addManifestation()
                .addCoding()
                .setCode("Anaphylaxis");
        when(emrResourcesRequestService.getAllergyIntoleranceResource(eq("allergy-123"), eq(authorizationHeader)))
                .thenReturn(mockAllergyIntolerance);

        // Act
        List<Bundle.BundleEntryComponent> result = allergyIntoleranceBundleProcessor.processBundleResource(patientSummaryResponse, authorizationHeader);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());

        Bundle.BundleEntryComponent entry = result.get(0);
        assertNotNull(entry.getResource());
        assertInstanceOf(AllergyIntolerance.class, entry.getResource());

        AllergyIntolerance processedAllergy = (AllergyIntolerance) entry.getResource();
        assertEquals("allergy-123", processedAllergy.getId());
        assertFalse(processedAllergy.getReaction().isEmpty());
        assertEquals("Anaphylaxis", processedAllergy.getReaction().get(0).getManifestation().get(0).getCoding().get(0).getCode());

        // Verify that the existing resource was fetched
        verify(emrResourcesRequestService).getAllergyIntoleranceResource("allergy-123", authorizationHeader);
    }

    @Test
    void testProcessBundleResource_WithNewAllergyIntolerance() {
        // Arrange
        AllergiesIntoleranceData allergyData = new AllergiesIntoleranceData();
        allergyData.setAllergen("Pollen");
        allergyData.setReaction("Sneezing");
        allergyData.setDateIdentified(LocalDate.of(2021, 1, 1));

        List<AllergiesIntoleranceData> allergyDataList = new ArrayList<>();
        allergyDataList.add(allergyData);
        patientSummaryResponse.setAllergiesIntoleranceData(allergyDataList);

        // Act
        List<Bundle.BundleEntryComponent> result = allergyIntoleranceBundleProcessor.processBundleResource(patientSummaryResponse, authorizationHeader);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.size());

        Bundle.BundleEntryComponent entry = result.get(0);
        assertNotNull(entry.getResource());
        assertInstanceOf(AllergyIntolerance.class, entry.getResource());

        AllergyIntolerance newAllergy = (AllergyIntolerance) entry.getResource();

        // Clinical Status
        assertEquals("active", newAllergy.getClinicalStatus().getCoding().get(0).getCode());
        assertEquals("http://terminology.hl7.org/CodeSystem/allergyintolerance-clinical", newAllergy.getClinicalStatus().getCoding().get(0).getSystem());

        // Verification Status
        assertEquals("confirmed", newAllergy.getVerificationStatus().getCoding().get(0).getCode());
        assertEquals("http://terminology.hl7.org/CodeSystem/allergyintolerance-verification", newAllergy.getVerificationStatus().getCoding().get(0).getSystem());

        // Allergy Type
        assertEquals(AllergyIntolerance.AllergyIntoleranceType.ALLERGY, newAllergy.getType());

        // Allergy Code
        assertEquals("Pollen", newAllergy.getCode().getCoding().get(0).getDisplay());
        assertEquals("Pollen", newAllergy.getCode().getCoding().get(0).getCode());
        assertEquals(SNOMED_INFO_SCT_SYSTEM, newAllergy.getCode().getCoding().get(0).getSystem());

        // Patient Reference
        assertEquals("Patient/" + patientSummaryResponse.getPatientId(), newAllergy.getPatient().getReference());
        assertEquals(patientSummaryResponse.getPatientFullName(), newAllergy.getPatient().getDisplay());

        // Onset Date
        assertEquals("2021-01-01", newAllergy.getOnsetDateTimeType().getValueAsString());

        // Asserter Reference
        assertEquals("Patient/" + patientSummaryResponse.getPatientId(), newAllergy.getAsserter().getReference());
        assertEquals(patientSummaryResponse.getPatientFullName(), newAllergy.getAsserter().getDisplay());

        // Reaction
        assertEquals(1, newAllergy.getReaction().size());
        assertEquals("Sneezing", newAllergy.getReaction().get(0).getManifestation().get(0).getCoding().get(0).getCode());

        // Verify no existing resource was fetched
        verify(emrResourcesRequestService, never()).getAllergyIntoleranceResource(any(), eq(authorizationHeader));
    }


    @Test
    void testProcessBundleResource_EmptyAllergyList() {
        // Arrange
        patientSummaryResponse.setAllergiesIntoleranceData(new ArrayList<>());

        // Act
        List<Bundle.BundleEntryComponent> result = allergyIntoleranceBundleProcessor.processBundleResource(patientSummaryResponse, authorizationHeader);

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());
        // No interaction should occur with the EmrResourcesRequestService
        verifyNoInteractions(emrResourcesRequestService);
    }

    @Test
    void testProcessBundleResource_NullAllergyList() {
        // Arrange
        patientSummaryResponse.setAllergiesIntoleranceData(null);

        // Act
        List<Bundle.BundleEntryComponent> result = allergyIntoleranceBundleProcessor.processBundleResource(patientSummaryResponse, authorizationHeader);

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());
        // No interaction should occur with the EmrResourcesRequestService
        verifyNoInteractions(emrResourcesRequestService);
    }
}
