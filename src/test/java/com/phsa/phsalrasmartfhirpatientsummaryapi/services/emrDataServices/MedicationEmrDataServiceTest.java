package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.MedicationData;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.MedicationStatementData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MedicationEmrDataServiceTest {

    @Mock
    private EmrFhirProperties emrFhirProperties;

    @Mock
    private RestTemplate restTemplate;

    private PatientSummaryResponse patientSummaryResponse;

    @InjectMocks
    private MedicationEmrDataService medicationEmrDataService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(emrFhirProperties.getServerBaseUrl()).thenReturn("http://localhost");
        when(emrFhirProperties.getMedicationStatementEndpoint()).thenReturn("/medication-statement");
        when(emrFhirProperties.getPatientParameter()).thenReturn("patient.id");

        patientSummaryResponse = new PatientSummaryResponse("12345");
    }

    @Test
    void testProcessData_SuccessfulResponse() throws Exception {
        // Arrange: Load JSON response from file
        String jsonResponse = new String(Files.readAllBytes(
                Paths.get("src/test/java/com/phsa/phsalrasmartfhirpatientsummaryapi/services/emrDataServices/responses/MedicationEmrDataResponse.json")),
                StandardCharsets.UTF_8
        );

        ResponseEntity<String> responseEntity = mock(ResponseEntity.class);
        when(responseEntity.getBody()).thenReturn(jsonResponse);

        String fullUrl = "http://localhost/medication-statement?patient.id=12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenReturn(responseEntity);

        // Act
        medicationEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        // Assert
        MedicationData medicationData = patientSummaryResponse.getMedicationData();
        assertNotNull(medicationData);

        // Validate medication notes
        assertNotNull(medicationData.getNote());
        assertTrue(medicationData.getNote().contains("ATACAND 16 MG TABLET"));
        assertTrue(medicationData.getNote().contains("APO-MOXIFLOXACIN 400 MG TABLET"));

        List<MedicationStatementData> medicationStatementList = medicationData.getMedicationStatementList();
        assertNotNull(medicationStatementList);
        assertEquals(6, medicationStatementList.size());

        MedicationStatementData firstMedication = medicationStatementList.get(0);
        assertEquals("934", firstMedication.getMedicationId());
        assertEquals("ATACAND 16 MG TABLET", firstMedication.getMedication());
        assertEquals(90.0, firstMedication.getDose());
        assertEquals("MG", firstMedication.getUnit());
        assertEquals("oral", firstMedication.getIndication());
        assertEquals("2024-08-07", firstMedication.getStartDate().toString());
        assertEquals("2025-08-02", firstMedication.getEndDate().toString());
        assertEquals("1D for 3.0 M", firstMedication.getFrequency());
        assertFalse(firstMedication.isPrn());

        MedicationStatementData secondMedication = medicationStatementList.get(1);
        assertEquals("933", secondMedication.getMedicationId());
        assertEquals("APO-MOXIFLOXACIN 400 MG TABLET", secondMedication.getMedication());
        assertEquals(5.0, secondMedication.getDose());
        assertEquals("MG", secondMedication.getUnit());
        assertEquals("oral", secondMedication.getIndication());
        assertEquals("2024-08-07", secondMedication.getStartDate().toString());
        assertEquals("2024-08-12", secondMedication.getEndDate().toString());
        assertEquals("1D for 5.0 D", secondMedication.getFrequency());
        assertFalse(secondMedication.isPrn());
    }

    @Test
    void testProcessData_EmptyResponse() {
        ResponseEntity<String> responseEntity = mock(ResponseEntity.class);
        when(responseEntity.getBody()).thenReturn("{}");

        String fullUrl = "http://localhost/medication-statement?patient.id=12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenReturn(responseEntity);

        medicationEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        MedicationData medicationData = patientSummaryResponse.getMedicationData();
        assertNotNull(medicationData);
        assertTrue(medicationData.getMedicationStatementList().isEmpty());
    }
}
