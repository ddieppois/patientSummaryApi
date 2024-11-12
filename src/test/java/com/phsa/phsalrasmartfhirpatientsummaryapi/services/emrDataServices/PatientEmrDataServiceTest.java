package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.PatientDemographicData;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PatientEmrDataServiceTest {

    @Mock
    private EmrFhirProperties emrFhirProperties;

    @Mock
    private RestTemplate restTemplate;

    private PatientSummaryResponse patientSummaryResponse;

    @InjectMocks
    private PatientEmrDataService patientEmrDataService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(emrFhirProperties.getServerBaseUrl()).thenReturn("http://localhost");
        when(emrFhirProperties.getPatientEndpoint()).thenReturn("/patient");

        patientSummaryResponse = new PatientSummaryResponse("12345");
    }

    @Test
    void testProcessData_SuccessfulResponse() throws Exception {
        String jsonResponse = new String(
                Files.readAllBytes(Paths.get("src/test/java/com/phsa/phsalrasmartfhirpatientsummaryapi/services/emrDataServices/responses/PatientEmrDataResponse.json")),
                StandardCharsets.UTF_8
        );

        ResponseEntity<String> responseEntity = mock(ResponseEntity.class);
        when(responseEntity.getBody()).thenReturn(jsonResponse);

        String fullUrl = "http://localhost/patient/12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenReturn(responseEntity);

        patientEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        PatientDemographicData demographicData = patientSummaryResponse.getPatientDemographicData();
        assertNotNull(demographicData);

        // Check that all mapped fields are present and correct
        assertEquals("12345", demographicData.getPatientId());
        assertEquals("John", demographicData.getFirstName());
        assertEquals("Doe", demographicData.getLastName());
        assertEquals("Johnny", demographicData.getNameUsed());
        assertEquals("male", demographicData.getGender());
        assertEquals("1990-01-01", demographicData.getDob().toString());
        assertEquals("H123456789", demographicData.getHealthNumber());
        assertEquals("English", demographicData.getPreferredLanguage());
        assertEquals("123 Main St, Anytown, CA 12345, USA", demographicData.getAddressLine());
        assertEquals("555-1234", demographicData.getHomePhone());
        assertEquals("555-5678", demographicData.getCellPhone());
        assertEquals("johndoe@example.com", demographicData.getEmail());
        assertEquals("Jane Doe", demographicData.getFamilyContact());
        assertEquals("Mother", demographicData.getRelationship());
        assertEquals("555-8765", demographicData.getFamilyPhone());
        assertEquals("67890", patientSummaryResponse.getPractitionerId());
        assertTrue(demographicData.getNotes().contains("Phone Comment: Preferred contact in the morning"));
        assertTrue(demographicData.getNotes().contains("Roster Status: Active"));
        assertTrue(demographicData.getNotes().contains("Newsletter Preference: Subscribed"));
        assertTrue(demographicData.getNotes().contains("Date Joined: 2020-01-01"));
        assertTrue(demographicData.getNotes().contains("Healthcard Type: Premium"));
        assertTrue(demographicData.getNotes().contains("Country of Origin: Canada"));
    }

    @Test
    void testProcessData_HttpClientError() {
        String fullUrl = "http://localhost/patient/12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST, "Bad Request"));

        patientEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        PatientDemographicData demographicData = patientSummaryResponse.getPatientDemographicData();
        assertNotNull(demographicData);
        assertEquals("12345", demographicData.getPatientId());
        assertNull(demographicData.getLastName());
        assertNull(demographicData.getFirstName());
        assertNull(demographicData.getDob());
        assertNull(demographicData.getGender());
    }

    @Test
    void testProcessData_HttpServerError() {
        String fullUrl = "http://localhost/patient/12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new HttpServerErrorException(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error"));

        patientEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        PatientDemographicData demographicData = patientSummaryResponse.getPatientDemographicData();
        assertNotNull(demographicData);
        assertEquals("12345", demographicData.getPatientId());
        assertNull(demographicData.getLastName());
        assertNull(demographicData.getFirstName());
        assertNull(demographicData.getDob());
        assertNull(demographicData.getGender());
    }

    @Test
    void testProcessData_EmptyResponse() {
        ResponseEntity<String> responseEntity = mock(ResponseEntity.class);
        when(responseEntity.getBody()).thenReturn("{}");

        String fullUrl = "http://localhost/patient/12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenReturn(responseEntity);

        patientEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        PatientDemographicData demographicData = patientSummaryResponse.getPatientDemographicData();
        assertNotNull(demographicData);
        assertNull(demographicData.getLastName());
        assertNull(demographicData.getFirstName());
        assertNull(demographicData.getGender());
    }
}
