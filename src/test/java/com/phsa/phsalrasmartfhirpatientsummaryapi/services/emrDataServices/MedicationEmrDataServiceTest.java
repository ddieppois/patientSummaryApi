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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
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

        List<MedicationStatementData> medicationStatementList = medicationData.getMedicationStatementList();
        assertNotNull(medicationStatementList);
        assertEquals(2, medicationStatementList.size());

        MedicationStatementData firstMedication = medicationStatementList.get(0);
        assertEquals("1", firstMedication.getMedicationId());
        assertEquals("Ibuprofen", firstMedication.getMedication());
        assertEquals("200 mg", firstMedication.getDose());
        assertEquals("2023-01-01", firstMedication.getStartDate().toString());
        assertEquals("2023-02-01", firstMedication.getEndDate().toString());

        MedicationStatementData secondMedication = medicationStatementList.get(1);
        assertEquals("2", secondMedication.getMedicationId());
        assertEquals("Paracetamol", secondMedication.getMedication());
        assertEquals("500 mg", secondMedication.getDose());
        assertEquals("2023-03-01", secondMedication.getStartDate().toString());
        assertEquals("2023-04-01", secondMedication.getEndDate().toString());

        String notes = medicationData.getNote();
        assertTrue(notes.contains("Take with food"));
        assertTrue(notes.contains("No alcohol"));
    }

    @Test
    void testProcessData_HttpClientError() {
        String fullUrl = "http://localhost/medication-statement?patient.id=12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST, "Bad Request"));

        medicationEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        assertNull(patientSummaryResponse.getMedicationData());
    }

    @Test
    void testProcessData_HttpServerError() {
        String fullUrl = "http://localhost/medication-statement?patient.id=12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new HttpServerErrorException(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error"));

        medicationEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        assertNull(patientSummaryResponse.getMedicationData());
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
