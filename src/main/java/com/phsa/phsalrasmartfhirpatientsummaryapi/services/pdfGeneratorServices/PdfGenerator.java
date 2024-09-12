package com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGeneratorServices;

import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import lombok.NonNull;

public interface PdfGenerator {
    byte[] generatePdf(@NonNull PatientSummaryResponse summary);
}
