package com.phsa.phsalrasmartfhirpatientsummaryapi.services.bundleServices.bundleProcessors;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.emrDataServices.EmrResourcesRequestService;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGeneratorServices.PatientSummaryPortraitPdfGeneratorService;
import lombok.extern.slf4j.Slf4j;
import org.hl7.fhir.r4.model.Binary;
import org.hl7.fhir.r4.model.Bundle;
import org.springframework.stereotype.Service;

import java.util.Base64;
import java.util.List;

@Slf4j
@Service
public class BinaryBundleProcessor extends AbstractBundleProcessor implements BundleProcessors {

    private final PatientSummaryPortraitPdfGeneratorService pdfGeneratorService;


    public BinaryBundleProcessor(EmrResourcesRequestService emrResourcesRequestService,
                                 PatientSummaryPortraitPdfGeneratorService pdfGeneratorService) {
        super(emrResourcesRequestService);
        this.pdfGeneratorService = pdfGeneratorService;
    }

    @Override
    public List<Bundle.BundleEntryComponent> processBundleResource(PatientSummaryResponse patientSummaryResponse, String authorizationHeader) {
        byte[] pdfData = pdfGeneratorService.generatePdf(patientSummaryResponse);

        if (pdfData == null || pdfData.length == 0) {
            log.error("Failed to generate PDF for patient summary response with ID: {}", patientSummaryResponse.getPatientId());
            return List.of();
        }

        Binary binary = createBinaryResource(pdfData, patientSummaryResponse.getPatientId());

        Bundle.BundleEntryComponent binaryEntry = new Bundle.BundleEntryComponent()
                .setResource(binary)
                .setFullUrl("urn:uuid:" + binary.getId());

        return List.of(binaryEntry);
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
