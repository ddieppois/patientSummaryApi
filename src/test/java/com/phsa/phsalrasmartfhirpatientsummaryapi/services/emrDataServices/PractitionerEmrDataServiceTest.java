package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.PractitionerData;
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

class PractitionerEmrDataServiceTest {

    @Mock
    private EmrFhirProperties emrFhirProperties;

    @Mock
    private RestTemplate restTemplate;

    private PatientSummaryResponse patientSummaryResponse;

    @InjectMocks
    private PractitionerEmrDataService practitionerEmrDataService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(emrFhirProperties.getServerBaseUrl()).thenReturn("http://localhost");
        when(emrFhirProperties.getPractitionerEndpoint()).thenReturn("/practitioner");

        patientSummaryResponse = new PatientSummaryResponse("12345");
        patientSummaryResponse.setPractitionerId("12345");
    }

    @Test
    void testProcessData_SuccessfulResponse() throws Exception {
        // Arrange: Load JSON response from file
        String jsonResponse = new String(Files.readAllBytes(
                Paths.get("src/test/java/com/phsa/phsalrasmartfhirpatientsummaryapi/services/emrDataServices/responses/PractitionerEmrDataResponse.json")),
                StandardCharsets.UTF_8
        );

        ResponseEntity<String> responseEntity = mock(ResponseEntity.class);
        when(responseEntity.getBody()).thenReturn(jsonResponse);

        String fullUrl = "http://localhost/practitioner/12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenReturn(responseEntity);

        // Act
        practitionerEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        // Assert
        PractitionerData practitionerData = patientSummaryResponse.getPractitionerData();
        assertNotNull(practitionerData);
        assertEquals("12345", practitionerData.getPractitionerId());
        assertEquals("John", practitionerData.getFirstName());
        assertEquals("Smith", practitionerData.getLastName());
        assertEquals("General Practitioner", practitionerData.getQualification().getDisplay());
    }

    @Test
    void testProcessData_HttpClientError() {
        String fullUrl = "http://localhost/practitioner/12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST, "Bad Request"));

        practitionerEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        PractitionerData practitionerData = patientSummaryResponse.getPractitionerData();
        assertNotNull(practitionerData);
        assertEquals("12345", practitionerData.getPractitionerId());
        assertNull(practitionerData.getLastName());
        assertNull(practitionerData.getFirstName());
        assertNull(practitionerData.getQualification());
    }

    @Test
    void testProcessData_HttpServerError() {
        String fullUrl = "http://localhost/practitioner/12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new HttpServerErrorException(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error"));

        practitionerEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        PractitionerData practitionerData = patientSummaryResponse.getPractitionerData();
        assertNotNull(practitionerData);
        assertEquals("12345", practitionerData.getPractitionerId());
        assertNull(practitionerData.getLastName());
        assertNull(practitionerData.getFirstName());
        assertNull(practitionerData.getQualification());
    }

    @Test
    void testProcessData_EmptyResponse() {
        ResponseEntity<String> responseEntity = mock(ResponseEntity.class);
        when(responseEntity.getBody()).thenReturn("{}");

        String fullUrl = "http://localhost/practitioner/12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenReturn(responseEntity);

        practitionerEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        PractitionerData practitionerData = patientSummaryResponse.getPractitionerData();
        assertNotNull(practitionerData);
        assertEquals("12345", practitionerData.getPractitionerId());
        assertNull(practitionerData.getFirstName());
        assertNull(practitionerData.getLastName());
        assertNull(practitionerData.getQualification());
    }

}
