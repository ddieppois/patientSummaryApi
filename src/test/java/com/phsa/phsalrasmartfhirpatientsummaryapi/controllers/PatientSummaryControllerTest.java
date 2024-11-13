package com.phsa.phsalrasmartfhirpatientsummaryapi.controllers;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PDFFormatEnum;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.OscarPSResponseProcessor;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.BundleGeneratorService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGeneratorServices.PatientSummaryLandscapePdfGeneratorService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGeneratorServices.PatientSummaryPortraitPdfGeneratorService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.utils.TestDataHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PatientSummaryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OscarPSResponseProcessor oscarPSResponseProcessor;

    @MockBean
    private PatientSummaryPortraitPdfGeneratorService portraitPdfGenerator;

    @MockBean
    private PatientSummaryLandscapePdfGeneratorService landscapePdfGenerator;

    @MockBean
    private BundleGeneratorService bundleGeneratorService;

    private PatientSummaryResponse sampleResponse;
    private static final String AUTH_HEADER = "Bearer testToken";
    private static final String PATIENT_ID = "12345";

    @BeforeEach
    void setUp() {
        sampleResponse = TestDataHelper.createSamplePatientSummary();
        sampleResponse.setPatientId(PATIENT_ID);
    }

    @Test
    void testGetPatientData() throws Exception {
        Mockito.when(oscarPSResponseProcessor.processPatientSummaryResponse(eq(PATIENT_ID), any(String.class)))
                .thenReturn(sampleResponse);

        mockMvc.perform(get("/api/patient/{patientId}", PATIENT_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.patientId").value(PATIENT_ID));
    }

    @Test
    void testGeneratePatientSummaryPdf_Portrait() throws Exception {
        byte[] pdfBytes = "Sample PDF Content".getBytes();
        Mockito.when(portraitPdfGenerator.generatePdf(any(PatientSummaryResponse.class)))
                .thenReturn(pdfBytes);

        mockMvc.perform(post("/api/patient/generate-pdf")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":\"" + PATIENT_ID + "\"}")
                        .param("orientation", PDFFormatEnum.PORTRAIT.name()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"PatientSummary_" + PATIENT_ID + ".pdf\""))
                .andExpect(content().bytes(pdfBytes));
    }

    @Test
    void testGeneratePatientSummaryPdf_Landscape() throws Exception {
        byte[] pdfBytes = "Sample PDF Content".getBytes();
        Mockito.when(landscapePdfGenerator.generatePdf(any(PatientSummaryResponse.class)))
                .thenReturn(pdfBytes);

        mockMvc.perform(post("/api/patient/generate-pdf")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":\"" + PATIENT_ID + "\"}")
                        .param("orientation", PDFFormatEnum.LANDSCAPE.name()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"PatientSummary_" + PATIENT_ID + ".pdf\""))
                .andExpect(content().bytes(pdfBytes));
    }

    @Test
    void testGenerateFhirBundle() throws Exception {
        String bundleJson = "{\"resourceType\":\"Bundle\"}";
        Mockito.when(bundleGeneratorService.generateFhirBundle(any(PatientSummaryResponse.class), any(String.class), any(String.class)))
                .thenReturn(bundleJson);

        mockMvc.perform(post("/api/patient/generate-fhir-bundle")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", AUTH_HEADER)
                        .header("PHSA-Authorization", AUTH_HEADER)
                        .content("{\"patientId\":\"" + PATIENT_ID + "\"}"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json(bundleJson));
    }

    @Test
    void testGetPatientData_MissingAuthorizationHeader() throws Exception {
        mockMvc.perform(get("/api/patient/{patientId}", PATIENT_ID))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testGeneratePatientSummaryPdf_MissingRequestBody() throws Exception {
        mockMvc.perform(post("/api/patient/generate-pdf")
                        .contentType(MediaType.APPLICATION_JSON)
                        .param("orientation", PDFFormatEnum.PORTRAIT.name()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testGeneratePatientSummaryPdf_InvalidOrientation() throws Exception {
        mockMvc.perform(post("/api/patient/generate-pdf")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":\"" + PATIENT_ID + "\"}")
                        .param("orientation", "INVALID_ORIENTATION"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testGenerateFhirBundle_NullRequestBody() throws Exception {
        mockMvc.perform(post("/api/patient/generate-fhir-bundle")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testGenerateFhirBundle_MissingAuthorizationHeader() throws Exception {
        mockMvc.perform(post("/api/patient/generate-fhir-bundle")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":\"" + PATIENT_ID + "\"}"))
                .andExpect(status().isBadRequest());
    }
}
