package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ProblemData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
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

@Disabled
class ProblemEmrDataServiceTest {

    @Mock
    private EmrFhirProperties emrFhirProperties;

    @Mock
    private RestTemplate restTemplate;

    private PatientSummaryResponse patientSummaryResponse;

    @InjectMocks
    private ProblemEmrDataService problemEmrDataService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(emrFhirProperties.getServerBaseUrl()).thenReturn("http://localhost");
        when(emrFhirProperties.getConditionEndpoint()).thenReturn("/condition");
        when(emrFhirProperties.getPatientParameter()).thenReturn("patient.id");

        patientSummaryResponse = new PatientSummaryResponse("12345");
    }

    @Test
    void testProcessData_SuccessfulResponse() throws Exception {
        // Load the JSON response from the file
        String jsonResponse = new String(
                Files.readAllBytes(Paths.get("src/test/java/com/phsa/phsalrasmartfhirpatientsummaryapi/services/emrDataServices/responses/ProblemsEmrDataResponse.json")),
                StandardCharsets.UTF_8
        );

        ResponseEntity<String> responseEntity = mock(ResponseEntity.class);
        when(responseEntity.getBody()).thenReturn(jsonResponse);

        String fullUrl = "http://localhost/condition?patient.id=12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenReturn(responseEntity);

        // Act
        problemEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        // Assert: Check the PatientSummaryResponse object for mapped data
        List<ProblemData> problemDataList = patientSummaryResponse.getProblemData();
        assertNotNull(problemDataList);
        assertEquals(2, problemDataList.size());

        ProblemData firstProblem = problemDataList.get(0);
        assertEquals("1", firstProblem.getConditionId());
        assertEquals("ICD-10 J45", firstProblem.getProblem());
        assertEquals("2022-01-15", firstProblem.getOnsetDate().toString());
        assertTrue(firstProblem.isActive());

        ProblemData secondProblem = problemDataList.get(1);
        assertEquals("2", secondProblem.getConditionId());
        assertEquals("ICD-10 I10", secondProblem.getProblem());
        assertEquals("2021-05-20", secondProblem.getOnsetDate().toString());
        assertFalse(secondProblem.isActive());
    }

    @Test
    void testProcessData_HttpClientError() {
        String fullUrl = "http://localhost/condition?patient.id=12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST, "Bad Request"));

        problemEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        assertNull(patientSummaryResponse.getProblemData());
    }

    @Test
    void testProcessData_HttpServerError() {
        String fullUrl = "http://localhost/condition?patient.id=12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new HttpServerErrorException(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error"));

        problemEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        assertNull(patientSummaryResponse.getProblemData());
    }

    @Test
    void testProcessData_EmptyResponse() {
        ResponseEntity<String> responseEntity = mock(ResponseEntity.class);
        when(responseEntity.getBody()).thenReturn("{}");

        String fullUrl = "http://localhost/condition?patient.id=12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenReturn(responseEntity);

        problemEmrDataService.processData(patientSummaryResponse, "Bearer test-token");

        List<ProblemData> problemDataList = patientSummaryResponse.getProblemData();
        assertNotNull(problemDataList);
        assertTrue(problemDataList.isEmpty());
    }
}
