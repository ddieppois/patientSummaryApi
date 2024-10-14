package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.AllergiesIntoleranceData;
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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AllergiesIntoleranceEmrDataServiceTest {

    @Mock
    private EmrFhirProperties emrFhirProperties;

    @Mock
    private RestTemplate restTemplate;

    private PatientSummaryResponse patientSummaryResponse;

    @InjectMocks
    private AllergiesIntoleranceEmrDataService allergiesIntoleranceEmrDataService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(emrFhirProperties.getServerBaseUrl()).thenReturn("http://localhost");
        when(emrFhirProperties.getAllergyIntoleranceEndpoint()).thenReturn("/allergy-intolerance");

        patientSummaryResponse = new PatientSummaryResponse("12345");
    }

    @Test
    void testProcessData_SuccessfulResponse() throws IOException {
        String jsonResponse = new String(Files.readAllBytes(
                Paths.get("src/test/java/com/phsa/phsalrasmartfhirpatientsummaryapi/services/emrDataServices/responses/AllergiesIntoleranceEmrDataResponse.json")),
                StandardCharsets.UTF_8);

        ResponseEntity<String> responseEntity = mock(ResponseEntity.class);
        when(responseEntity.getBody()).thenReturn(jsonResponse);

        String fullUrl = "http://localhost/allergy-intolerance?patient.id=12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenReturn(responseEntity);

        allergiesIntoleranceEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        List<AllergiesIntoleranceData> allergiesDataList = patientSummaryResponse.getAllergiesIntoleranceData();
        assertNotNull(allergiesDataList);
        assertEquals(3, allergiesDataList.size());

        AllergiesIntoleranceData firstAllergy = allergiesDataList.get(0);
        assertEquals("1", firstAllergy.getId());
        assertEquals("Pollen", firstAllergy.getAllergen());
        assertEquals("Sneezing", firstAllergy.getReaction());
        assertEquals("2023-01-01", firstAllergy.getDateIdentified().toString());

        AllergiesIntoleranceData secondAllergy = allergiesDataList.get(1);
        assertEquals("2", secondAllergy.getId());
        assertEquals("Peanuts", secondAllergy.getAllergen());
        assertEquals("Hives", secondAllergy.getReaction());
        assertEquals("2022-06-01", secondAllergy.getDateIdentified().toString());

        AllergiesIntoleranceData thirdAllergy = allergiesDataList.get(2);
        assertEquals("3", thirdAllergy.getId());
        assertEquals("Dust", thirdAllergy.getAllergen());
        assertEquals("Coughing", thirdAllergy.getReaction());
        assertEquals("2021-11-15", thirdAllergy.getDateIdentified().toString());
    }

    @Test
    void testProcessData_HttpClientError() {
        String fullUrl = "http://localhost/allergy-intolerance?patient.id=12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST, "Bad Request"));

        allergiesIntoleranceEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        assertNull(patientSummaryResponse.getAllergiesIntoleranceData());
    }

    @Test
    void testProcessData_HttpServerError() {
        String fullUrl = "http://localhost/allergy-intolerance?patient.id=12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new HttpServerErrorException(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error"));

        allergiesIntoleranceEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        assertNull(patientSummaryResponse.getAllergiesIntoleranceData());
    }

    @Test
    void testProcessData_EmptyResponse() {
        ResponseEntity<String> responseEntity = mock(ResponseEntity.class);
        when(responseEntity.getBody()).thenReturn("{}");

        String fullUrl = "http://localhost/allergy-intolerance?patient.id=12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenReturn(responseEntity);

        allergiesIntoleranceEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        List<AllergiesIntoleranceData> allergiesDataList = patientSummaryResponse.getAllergiesIntoleranceData();
        assertNotNull(allergiesDataList);
        assertTrue(allergiesDataList.isEmpty());
    }
}
