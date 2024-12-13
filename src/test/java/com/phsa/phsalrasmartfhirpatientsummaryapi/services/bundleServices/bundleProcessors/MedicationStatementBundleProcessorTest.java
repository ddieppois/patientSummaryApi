package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.MedicationData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.MedicationStatementData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.utils.TestDataHelper;
import org.hl7.fhir.r4.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleUtils.UNKOWN_SYSTEM;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class MedicationStatementBundleProcessorTest {

    @Mock
    private EmrResourcesRequestService emrResourcesRequestService;

    @InjectMocks
    private MedicationStatementBundleProcessor processor;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testProcessBundleResource_WithNewMedicationStatement() {
        // Arrange
        PatientSummaryResponse summary = TestDataHelper.createSamplePatientSummary();
        MedicationStatementData sampleMedication = summary.getMedicationData().getMedicationStatementList().get(0);
        sampleMedication.setMedicationId(null);

        // Act
        List<Bundle.BundleEntryComponent> entries = processor.processBundleResource(summary, "auth-header");

        // Assert
        assertEquals(1, entries.size());
        Bundle.BundleEntryComponent entry = entries.get(0);
        assertTrue(entry.getResource() instanceof MedicationStatement);

        MedicationStatement medicationStatement = (MedicationStatement) entry.getResource();

        // Verify MedicationStatement Fields
        assertEquals(MedicationStatement.MedicationStatementStatus.ACTIVE, medicationStatement.getStatus());

        // Medication Code
        CodeableConcept medicationCode = medicationStatement.getMedicationCodeableConcept();
        assertEquals(sampleMedication.getMedication(), medicationCode.getText());
        Coding coding = medicationCode.getCodingFirstRep();
        assertEquals(sampleMedication.getMedication(), coding.getCode());
        assertEquals(sampleMedication.getMedication(), coding.getDisplay());
        assertEquals(UNKOWN_SYSTEM, coding.getSystem());

        // Patient Reference
        assertEquals("Patient/" + summary.getPatientId(), medicationStatement.getSubject().getReference());
        assertEquals(summary.getPatientFullName(), medicationStatement.getSubject().getDisplay());

        // Effective Period
        if (sampleMedication.getStartDate() != null || sampleMedication.getEndDate() != null) {
            Period effectivePeriod = medicationStatement.getEffectivePeriod();
            assertNotNull(effectivePeriod);
            assertEquals(sampleMedication.getStartDate().toString(), effectivePeriod.getStartElement().getValueAsString());
            assertEquals(sampleMedication.getEndDate().toString(), effectivePeriod.getEndElement().getValueAsString());
        }

        // Dosage
        assertFalse(medicationStatement.getDosage().isEmpty());
        Dosage dosage = medicationStatement.getDosageFirstRep();
        assertEquals(sampleMedication.getDose() + " " + sampleMedication.getUnit() + " " + sampleMedication.getFrequency(), dosage.getText());
        assertEquals(sampleMedication.isPrn(), dosage.getAsNeededBooleanType().booleanValue());

        // Dose Quantity
        Quantity doseQuantity = dosage.getDoseAndRateFirstRep().getDoseQuantity();
        assertNotNull(doseQuantity);
        assertEquals(sampleMedication.getDose(), doseQuantity.getValue().doubleValue());
        assertEquals(sampleMedication.getUnit(), doseQuantity.getUnit());
        assertEquals("http://unitsofmeasure.org", doseQuantity.getSystem());
        assertEquals(sampleMedication.getUnit(), doseQuantity.getCode());


        // Indication
        if (sampleMedication.getIndication() != null && !sampleMedication.getIndication().isEmpty()) {
            Coding routeCoding = dosage.getRoute().getCodingFirstRep();
            assertEquals(sampleMedication.getIndication(), routeCoding.getDisplay());
        }

        // Notes
        assertFalse(medicationStatement.getNote().isEmpty());
        Annotation note = medicationStatement.getNoteFirstRep();
        assertEquals(summary.getMedicationData().getNote(), note.getText());
    }

    @Test
    void testProcessBundleResource_WithExistingMedicationStatement() {
        // Arrange
        PatientSummaryResponse summary = TestDataHelper.createSamplePatientSummary();
        MedicationStatementData sampleMedication = summary.getMedicationData().getMedicationStatementList().get(0);
        sampleMedication.setMedicationId("existing-id");
        MedicationStatement mockMedicationStatement = new MedicationStatement();
        mockMedicationStatement.setId("existing-id");

        // Mock the behavior for existing MedicationStatement
        when(emrResourcesRequestService.getMedicationStatementResource(sampleMedication.getMedicationId(), "auth-header"))
                .thenReturn(mockMedicationStatement);

        // Act
        List<Bundle.BundleEntryComponent> entries = processor.processBundleResource(summary, "auth-header");

        // Assert
        assertEquals(1, entries.size());
        Bundle.BundleEntryComponent entry = entries.get(0);
        assertInstanceOf(MedicationStatement.class, entry.getResource());
        MedicationStatement medicationStatement = (MedicationStatement) entry.getResource();

        // Check that the returned MedicationStatement is the mock
        assertEquals("existing-id", medicationStatement.getId());
    }

    @Test
    void testProcessBundleResource_WithEmptyMedicationData() {
        // Arrange
        PatientSummaryResponse summary = new PatientSummaryResponse(); // No MedicationData set

        // Act
        List<Bundle.BundleEntryComponent> entries = processor.processBundleResource(summary, "auth-header");

        // Assert
        assertTrue(entries.isEmpty());
    }

    @Test
    void testProcessBundleResource_WithNullMedicationDataList() {
        // Arrange
        PatientSummaryResponse summary = TestDataHelper.createSamplePatientSummary();
        MedicationData medicationData = new MedicationData();
        medicationData.setMedicationStatementList(null); // Null list
        summary.setMedicationData(medicationData);

        // Act
        List<Bundle.BundleEntryComponent> entries = processor.processBundleResource(summary, "auth-header");

        // Assert
        assertTrue(entries.isEmpty());
    }
}
