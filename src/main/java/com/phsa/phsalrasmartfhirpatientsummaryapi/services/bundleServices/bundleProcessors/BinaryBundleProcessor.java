package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGeneratorServices.PatientSummaryPortraitPdfGeneratorService;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.Binary;
import org.springframework.stereotype.Service;

import java.util.Base64;

@Slf4j
@Service
public class BinaryBundleProcessor extends AbstractBundleProcessor {

    private final PatientSummaryPortraitPdfGeneratorService pdfGeneratorService;


    public BinaryBundleProcessor(EmrResourcesRequestService emrResourcesRequestService,
                                 PatientSummaryPortraitPdfGeneratorService pdfGeneratorService) {
        super(emrResourcesRequestService);
        this.pdfGeneratorService = pdfGeneratorService;
    }

    public Binary processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        byte[] pdfData = pdfGeneratorService.generatePdf(patientSummaryResponse);

        if (pdfData == null || pdfData.length == 0) {
            log.error("Failed to generate PDF for patient summary response with ID: {}", patientSummaryResponse.getPatientId());
            return null;
        }

        return createBinaryResource(pdfData, patientSummaryResponse.getPatientId());

    }

    private Binary createBinaryResource(byte[] pdfData, String patientId) {
        String base64EncodedData = Base64.getEncoder().encodeToString(pdfData);

        Binary binary = new Binary();
        binary.setId("PatientSummaryPDF-" + patientId);
        binary.setContentType("application/pdf");
        binary.setData(base64EncodedData.getBytes());

        return binary;
    }
}
