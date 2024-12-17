package com.phsa.phsalrasmartfhirpatientsummaryapi.services;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.*;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.local.ObservationLocalEmrDataService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.local.OrganizationLocalEmrDataService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.phsa.ImmunizationPhsaDataService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class OscarPSResponseProcessorTest {

    @Mock
    private PatientEmrDataService patientEmrDataService;

    @Mock
    private PractitionerEmrDataService practitionerEmrDataService;

    @Mock
    private OrganizationLocalEmrDataService organizationLocalEmrDataService;

    @Mock
    private AllergiesIntoleranceEmrDataService allergiesIntoleranceEmrDataService;

    @Mock
    private ProcedureErmDataService procedureErmDataService;

    @Mock
    private MedicationEmrDataService medicationEmrDataService;

    @Mock
    private ProblemEmrDataService problemEmrDataService;

    @Mock
    private ObservationLocalEmrDataService observationLocalEmrDataService;

    @InjectMocks
    private OscarPSResponseProcessor oscarPSResponseProcessor;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testProcessPatientSummaryResponse() {
        // Arrange
        String patientId = "12345";
        String authorizationHeader = "Bearer token";
        PatientSummaryResponse expectedResponse = new PatientSummaryResponse(patientId);

        // Act
        PatientSummaryResponse actualResponse = oscarPSResponseProcessor.processPatientSummaryResponse(patientId, authorizationHeader);

        // Assert
        assertEquals(expectedResponse.getPatientId(), actualResponse.getPatientId());

        // Verify each processData method was called with the correct arguments
        verify(patientEmrDataService).processData(actualResponse, authorizationHeader);
        verify(practitionerEmrDataService).processData(actualResponse, authorizationHeader);
        verify(organizationLocalEmrDataService).processData(actualResponse, authorizationHeader);
        verify(allergiesIntoleranceEmrDataService).processData(actualResponse, authorizationHeader);
        verify(procedureErmDataService).processData(actualResponse, authorizationHeader);
        verify(medicationEmrDataService).processData(actualResponse, authorizationHeader);
        verify(problemEmrDataService).processData(actualResponse, authorizationHeader);
        verify(observationLocalEmrDataService).processData(actualResponse, authorizationHeader);
    }
}
