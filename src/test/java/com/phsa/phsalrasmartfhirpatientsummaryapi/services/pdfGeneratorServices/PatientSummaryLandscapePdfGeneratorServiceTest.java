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
class PatientSummaryLandscapePdfGeneratorServiceTest {

    private PatientSummaryLandscapePdfGeneratorService pdfGeneratorService;

    @BeforeEach
    void setUp() {
        pdfGeneratorService = new PatientSummaryLandscapePdfGeneratorService();
    }

    @Test
    void testGeneratePdf() throws Exception {
        // Use TestHelper to create sample data with expected values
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

        // Verify section headers and data titles under Patient Information
        assertTrue(normalizedText.contains("Patient Information"));
        assertTrue(normalizedText.contains("Patient Name: John Doe"));
        assertTrue(normalizedText.contains("DOB: 1980-05-20"));
        assertTrue(normalizedText.contains("Gender: male"));
        assertTrue(normalizedText.contains("Gender Identity:"));
        assertTrue(normalizedText.contains("Personal Health Number: 123456789"));
        assertTrue(normalizedText.contains("Cell Phone: 555-555-1234"));
        assertTrue(normalizedText.contains("Home Phone: 555-555-5678"));
        assertTrue(normalizedText.contains("Email: john.doe@example.com"));
        assertTrue(normalizedText.contains("Preferred Language: English"));
        assertTrue(normalizedText.contains("Interpreter Needed: No"));
//        assertTrue(normalizedText.contains("Address: 123 Main St, Anytown, USA"));
        assertTrue(normalizedText.contains("Family Contact: Jane Doe"));
        assertTrue(normalizedText.contains("Relationship: Spouse"));
        assertTrue(normalizedText.contains("Family Phone: 555-555-4321"));
        assertTrue(normalizedText.contains("Notes: Patient has no known allergies."));

        // Verify section headers and data titles under Practitioner Information
        assertTrue(normalizedText.contains("Practitioner Information"));
        assertTrue(normalizedText.contains("Practitioner Name: Dr. Alice Smith"));
        assertTrue(normalizedText.contains("MSP:"));
//        assertTrue(normalizedText.contains("Qualification: General Practitioner"));
        assertTrue(normalizedText.contains("Phone: 555-555-8765"));
        assertTrue(normalizedText.contains("Alternate Phone: 555-555-8766"));
        assertTrue(normalizedText.contains("Is most responsible provider: Yes"));
        assertTrue(normalizedText.contains("Address: 456 Clinic Dr, Medicity"));
        assertTrue(normalizedText.contains("Fax: 555-555-8767"));

        // Verify section headers and data titles under Problems
        assertTrue(normalizedText.contains("Problems"));
        assertTrue(normalizedText.contains("Active Problems"));
        assertTrue(normalizedText.contains("Problem Onset Date"));
        assertTrue(normalizedText.contains("Hypertension 2020-01-01"));

        // Verify section headers and data titles under Procedures
        assertTrue(normalizedText.contains("Procedures"));
        assertTrue(normalizedText.contains("Procedure: Appendectomy"));
        assertTrue(normalizedText.contains("Date Performed: 2019-05-20"));
        assertTrue(normalizedText.contains("Notes: Routine procedure"));

        // Verify section headers and data titles under Medications
        assertTrue(normalizedText.contains("Medications"));
        assertTrue(normalizedText.contains("Medication: Ibuprofen"));
        assertTrue(normalizedText.contains("Dose: 200"));
        assertTrue(normalizedText.contains("Unit: MG"));
        assertTrue(normalizedText.contains("Frequency: Every 6 hours"));
        assertTrue(normalizedText.contains("PRN: No"));
        assertTrue(normalizedText.contains("Start Date: 2023-01-01"));
        assertTrue(normalizedText.contains("End Date: 2023-02-01"));
        assertTrue(normalizedText.contains("Notes: Take Ibuprofen with food to avoid stomach upset."));

        // Verify section headers and data titles under Allergies & Intolerances
        assertTrue(normalizedText.contains("Allergies & Intolerances"));
        assertTrue(normalizedText.contains("Allergen: Peanuts"));
        assertTrue(normalizedText.contains("Reaction: Anaphylaxis"));
        assertTrue(normalizedText.contains("Date Identified: 2018-08-15"));
    }
}
