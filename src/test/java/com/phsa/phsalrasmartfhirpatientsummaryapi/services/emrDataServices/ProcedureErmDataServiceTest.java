package com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices;

import com.phsa.phsalrasmartfhirpatientsummaryapi.configuration.EmrFhirProperties;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.ProcedureData;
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
class ProcedureErmDataServiceTest {

    @Mock
    private EmrFhirProperties emrFhirProperties;

    @Mock
    private RestTemplate restTemplate;

    private PatientSummaryResponse patientSummaryResponse;

    @InjectMocks
    private ProcedureErmDataService procedureErmDataService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(emrFhirProperties.getServerBaseUrl()).thenReturn("http://localhost");
        when(emrFhirProperties.getProcedureEndpoint()).thenReturn("/procedure");
        when(emrFhirProperties.getPatientParameter()).thenReturn("patient.id");

        patientSummaryResponse = new PatientSummaryResponse("12345");
    }

    @Test
    void testProcessData_SuccessfulResponse() throws Exception {
        // Load the JSON response from the file
        String jsonResponse = new String(
                Files.readAllBytes(Paths.get("src/test/java/com/phsa/phsalrasmartfhirpatientsummaryapi/services/emrDataServices/responses/ProcedureEmrDataResponse.json")),
                StandardCharsets.UTF_8
        );

        ResponseEntity<String> responseEntity = mock(ResponseEntity.class);
        when(responseEntity.getBody()).thenReturn(jsonResponse);

        String fullUrl = "http://localhost/procedure?patient.id=12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenReturn(responseEntity);

        // Act
        procedureErmDataService.processData(patientSummaryResponse, "Bearer test-token");

        // Assert: Verify that the PatientSummaryResponse object has the mapped data
        List<ProcedureData> procedureDataList = patientSummaryResponse.getProcedureData();
        assertNotNull(procedureDataList);
        assertEquals(3, procedureDataList.size());

        ProcedureData firstProcedure = procedureDataList.get(0);
        assertEquals("1", firstProcedure.getProcedureId());
        assertEquals("Appendectomy", firstProcedure.getProcedure());
        assertEquals("2021-06-15", firstProcedure.getDatePerformed().toString());
        assertEquals("Surgery was successful with no complications.", firstProcedure.getNote());

        ProcedureData secondProcedure = procedureDataList.get(1);
        assertEquals("2", secondProcedure.getProcedureId());
        assertEquals("Knee Replacement", secondProcedure.getProcedure());
        assertEquals("2020-09-10", secondProcedure.getDatePerformed().toString());
        assertEquals("Post-operative recovery was normal.", secondProcedure.getNote());

        ProcedureData thirdProcedure = procedureDataList.get(2);
        assertEquals("3", thirdProcedure.getProcedureId());
        assertEquals("Minor Procedure", thirdProcedure.getProcedure());
        assertEquals("2022-01-20", thirdProcedure.getDatePerformed().toString());
        assertEquals("Follow-up required in 6 months.", thirdProcedure.getNote());
    }

    @Test
    void testProcessData_HttpClientError() {
        String fullUrl = "http://localhost/procedure?patient.id=12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST, "Bad Request"));

        procedureErmDataService.processData(patientSummaryResponse, "Bearer test-token");

        assertNull(patientSummaryResponse.getProcedureData());
    }

    @Test
    void testProcessData_HttpServerError() {
        String fullUrl = "http://localhost/procedure?patient.id=12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new HttpServerErrorException(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error"));

        procedureErmDataService.processData(patientSummaryResponse, "Bearer test-token");

        assertNull(patientSummaryResponse.getProcedureData());
    }

    @Test
    void testProcessData_EmptyResponse() {
        ResponseEntity<String> responseEntity = mock(ResponseEntity.class);
        when(responseEntity.getBody()).thenReturn("{}");

        String fullUrl = "http://localhost/procedure?patient.id=12345";
        when(restTemplate.exchange(eq(fullUrl), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenReturn(responseEntity);

        procedureErmDataService.processData(patientSummaryResponse, "Bearer test-token");

        List<ProcedureData> procedureDataList = patientSummaryResponse.getProcedureData();
        assertNotNull(procedureDataList);
        assertTrue(procedureDataList.isEmpty());
    }
}
