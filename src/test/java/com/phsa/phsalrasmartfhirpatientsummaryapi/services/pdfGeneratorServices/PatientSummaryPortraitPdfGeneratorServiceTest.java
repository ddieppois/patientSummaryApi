package com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGeneratorServices;

import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.canvas.parser.PdfTextExtractor;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.utils.TestDataHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.assertTrue;

@Disabled
class PatientSummaryPortraitPdfGeneratorServiceTest {

    private PatientSummaryPortraitPdfGeneratorService pdfGeneratorService;

    @BeforeEach
    void setUp() {
        pdfGeneratorService = new PatientSummaryPortraitPdfGeneratorService();
    }

    @Test
    void testGeneratePdf() throws Exception {
        // Use TestHelper to create a sample PatientSummaryResponse object with expected values
        PatientSummaryResponse summary = TestDataHelper.createSamplePatientSummary();

        // Generate the PDF
        byte[] pdfBytes = pdfGeneratorService.generatePdf(summary);

        // Initialize a StringBuilder to hold the full text from the PDF
        StringBuilder pdfText = new StringBuilder();

        // Read PDF content and extract text from all pages
        try (PdfDocument pdfDoc = new PdfDocument(new PdfReader(new ByteArrayInputStream(pdfBytes)))) {
            int numberOfPages = pdfDoc.getNumberOfPages();
            for (int i = 1; i <= numberOfPages; i++) {
                pdfText.append(PdfTextExtractor.getTextFromPage(pdfDoc.getPage(i)));
            }
        }

        // Normalize the text by replacing multiple spaces with a single space
        String normalizedText = pdfText.toString().replaceAll("\\s+", " ");

        // Check for Patient Information section and field values
        assertTrue(normalizedText.contains("Patient Summary for John Doe #12345"));
        assertTrue(normalizedText.contains("Patient Information"));
        assertTrue(normalizedText.contains("Last Name First Name Name Used Doe John"));
        assertTrue(normalizedText.contains("Date of Birth Gender Gender Identity 1980-05-20 male"));
        assertTrue(normalizedText.contains("Personal Health Number Cell Phone Home Phone 123456789 555-555-1234 555-555-5678"));
        assertTrue(normalizedText.contains("Preferred Language Interpreter Needed? Email English No john.doe@example.com"));
//        assertTrue(normalizedText.contains("Address 123 Main St, Anytown, USA"));
        assertTrue(normalizedText.contains("Family Contact Relationship Family Phone Jane Doe Spouse 555-555-4321"));
        assertTrue(normalizedText.contains("Notes Patient has no known allergies."));

        // Check for Provider/Source Information section and field values
        assertTrue(normalizedText.contains("Provider/Source Information"));
        assertTrue(normalizedText.contains("Last Name First Name MSP Smith Dr. Alice"));
        assertTrue(normalizedText.contains("Qualification Phone Alternate Phone General Practitioner 555-555-8765 555-555-8766"));
        assertTrue(normalizedText.contains("Is most responsible provider Yes"));
        assertTrue(normalizedText.contains("Address Fax 555-555-8767 456 Clinic Dr, Medicity"));

        // Check for Problems section and specific problem details
//        assertTrue(normalizedText.contains("Problems List of clinical conditions, problems, diagnoses, or other events, situations, issues, or clinical concepts that have/had risen to a level of concern. Can include the name of other clinicians (e.g., specialists) involved in addressing the problem in the free text section."));
        assertTrue(normalizedText.contains("Active Problems"));
        assertTrue(normalizedText.contains("Problem Onset Date Hypertension 2020-01-01"));

        // Check for Procedures section and specific procedure details
        assertTrue(normalizedText.contains("Procedures A description of the patient's past procedures pertinent to the summary. Can include the name of the specialist who performed the procedure in the free text section."));
        assertTrue(normalizedText.contains("Procedure and notes Date Performed Appendectomy 2019-05-20"));
        assertTrue(normalizedText.contains("Routine procedure"));

        // Check for Medications section and specific medication details
        assertTrue(normalizedText.contains("Medications"));
        assertTrue(normalizedText.contains("Frequency PRN? Start Date End Date Ibuprofen 200.0 Every 6 hours 2023-01-01 2023-02-01"));
        assertTrue(normalizedText.contains("Notes Take Ibuprofen with food to avoid stomach upset."));

        // Check for Allergies & Intolerances section and specific allergy details
        assertTrue(normalizedText.contains("Allergies & Intolerances"));
        assertTrue(normalizedText.contains("Allergen Reaction Date Identified Peanuts Anaphylaxis 2018-08-15"));
    }


}
