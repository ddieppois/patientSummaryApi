package com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGeneratorServices;

import com.itextpdf.io.source.ByteArrayOutputStream;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.element.Text;
import com.itextpdf.layout.properties.UnitValue;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.*;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGeneratorServices.utils.PdfGeneratorHelper.*;

@Slf4j
@Service
public class PatientSummaryLandscapePdfGeneratorService implements PdfGenerator {

    public byte[] generatePdf(@NonNull PatientSummaryResponse summary) {

        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        PdfWriter writer = new PdfWriter(byteArrayOutputStream);
        PdfDocument pdf = new PdfDocument(writer);
        Document document = new Document(pdf, PageSize.A4.rotate()); // Landscape mode

        String patientName = safeValue(summary.getPatientFullName());
        Paragraph title = new Paragraph("Patient Summary for " + patientName)
                .setFontSize(18)
                .setBold()
                .setTextAlignment(com.itextpdf.layout.properties.TextAlignment.CENTER)
                .setMarginBottom(20);
        document.add(title);

        generatePatientPractitionerSection(summary, document);
        addPatientPractitionerVerticalSpace(document);

        generateProblemsProceduresSection(summary, document);
        addVerticalSpace(document);

        generateMedicationsAllergiesSection(summary, document);
        addVerticalSpace(document);
        generateImmunizationSection(summary, document);

        document.close();
        return byteArrayOutputStream.toByteArray();
    }

    // Generate a standalone Immunization section
    private void generateImmunizationSection(PatientSummaryResponse summary, Document document) {
        // Header for the Immunization section
        Table headerTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();
        headerTable.addCell(createCell("Immunization", true).setBorder(Border.NO_BORDER));  // Left header for Immunization
        headerTable.addCell(createCell("", false).setBorder(Border.NO_BORDER));  // Spacer
        headerTable.addCell(createCell("", false).setBorder(Border.NO_BORDER));  // Right header (empty)

        document.add(headerTable);

        // Add vertical space between headers and the Immunization section content
        addVerticalSpace(document);

        // Create a table layout for Immunization
        Table immunizationTable = new Table(UnitValue.createPercentArray(new float[]{100})).useAllAvailableWidth();
        boolean alternate = false; // Track background color toggle

        if (summary.getImmunizationData() != null && !summary.getImmunizationData().isEmpty()) {
            // Loop through immunization data and add to the table
            for (ImmunizationData immunization : summary.getImmunizationData()) {
                Paragraph immunizationParagraph = new Paragraph();

                immunizationParagraph.add(createBoldText("Agent: "))
                        .add(safeValue(immunization.getAgent()) + "\n");
                immunizationParagraph.add(createBoldText("Date Administered: "))
                        .add(safeValue(immunization.getDateAdministered()) + "\n");

                Cell immunizationCell = new Cell().add(immunizationParagraph)
                        .setBorder(new SolidBorder(LIGHT_GRAY_COLOR, 1))
                        .setBackgroundColor(alternate ? LIGHT_GRAY_COLOR : WHITE_COLOR); // Alternate background color
                immunizationTable.addCell(immunizationCell);

                alternate = !alternate; // Toggle color for the next row
            }
        } else {
            // Add a placeholder if no data is available
            immunizationTable.addCell(new Cell().add(new Paragraph("No immunization data available")).setBorder(Border.NO_BORDER));
        }

        // Add the immunization table to the document
        document.add(immunizationTable);
    }

    private void generatePatientPractitionerSection(PatientSummaryResponse summary, Document document) {
        // Create the headers for the section
        Table headerTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();
        headerTable.addCell(createCell("Patient Information", true).setBorder(Border.NO_BORDER));
        headerTable.addCell(createCell("", false).setBorder(Border.NO_BORDER)); // Spacer
        headerTable.addCell(createCell("Practitioner Information", true).setBorder(Border.NO_BORDER));
        document.add(headerTable);

        addVerticalSpace(document); // Add space between the header and content

        // Create the two-column layout for Patient and Practitioner sections
        Table twoColumnTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();

        // LEFT COLUMN: Patient Information
        if (summary.getPatientDemographicData() != null) {
            Table patientTable = new Table(UnitValue.createPercentArray(new float[]{100})).useAllAvailableWidth();
            Paragraph patientParagraph = generatePatientParagraph(summary.getPatientDemographicData());
            patientTable.addCell(new Cell().add(patientParagraph).setBorder(Border.NO_BORDER));

            twoColumnTable.addCell(new Cell().add(patientTable).setBorder(new SolidBorder(LIGHT_GRAY_COLOR, 1)));
        } else {
            twoColumnTable.addCell(createEmptyCell(1, 1, false).setBorder(Border.NO_BORDER)); // Empty cell if no data
        }

        // MIDDLE COLUMN: Spacer
        twoColumnTable.addCell(createCell("", false).setBorder(Border.NO_BORDER)); // Empty spacer

        // RIGHT COLUMN: Practitioner Information
        if (summary.getPractitionerData() != null) {
            Table practitionerTable = new Table(UnitValue.createPercentArray(new float[]{100})).useAllAvailableWidth();
            Paragraph practitionerParagraph = generatePractitionerParagraph(summary.getPractitionerData());
            practitionerTable.addCell(new Cell().add(practitionerParagraph).setBorder(Border.NO_BORDER));

            twoColumnTable.addCell(new Cell().add(practitionerTable).setBorder(new SolidBorder(LIGHT_GRAY_COLOR, 1)));
        } else {
            twoColumnTable.addCell(createEmptyCell(1, 1, false).setBorder(Border.NO_BORDER)); // Empty cell if no data
        }

        // Add the two-column table to the document
        document.add(twoColumnTable);
    }

    // Generate Problems and Procedures sections side by side with headers and space between
    private void generateProblemsProceduresSection(PatientSummaryResponse summary, Document document) {
        // Header for Problems and Procedures
        Table headerTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();
        headerTable.addCell(createCell("Problems", true).setBorder(Border.NO_BORDER));
        headerTable.addCell(createCell("", false).setBorder(Border.NO_BORDER)); // Spacer
        headerTable.addCell(createCell("Procedures", true).setBorder(Border.NO_BORDER));
        document.add(headerTable);

        addVerticalSpace(document);

        // Create a two-column layout for Problems and Procedures
        Table twoColumnTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();

        // LEFT COLUMN: Problems
        if (summary.getProblemData() != null && !summary.getProblemData().isEmpty()) {
            Table problemsTable = new Table(UnitValue.createPercentArray(new float[]{100})).useAllAvailableWidth();
            boolean alternate = false; // Track background color toggle
            for (ProblemData problem : summary.getProblemData()) {
                Paragraph problemParagraph = new Paragraph();
                problemParagraph.add(createBoldText("Problem: ")).add(safeValue(problem.getProblem()) + "\n");
                problemParagraph.add(createBoldText("Onset Date: ")).add(safeValue(problem.getOnsetDate()) + "\n");
                problemParagraph.add(createBoldText("Active: ")).add((problem.isActive() ? "Yes" : "No") + "\n");
                problemParagraph.add(createBoldText("Notes: ")).add(safeValue(problem.getNote()) + "\n");

                Cell problemCell = new Cell().add(problemParagraph)
                        .setBorder(new SolidBorder(LIGHT_GRAY_COLOR, 1))
                        .setBackgroundColor(alternate ? LIGHT_GRAY_COLOR : WHITE_COLOR); // Alternate background color
                problemsTable.addCell(problemCell);

                alternate = !alternate; // Toggle color for the next row
            }
            twoColumnTable.addCell(new Cell().add(problemsTable).setBorder(Border.NO_BORDER));
        } else {
            twoColumnTable.addCell(createEmptyCell(1, 1, false).setBorder(Border.NO_BORDER)); // No Problems
        }

        // Spacer between columns
        twoColumnTable.addCell(createCell("", false).setBorder(Border.NO_BORDER));

        // RIGHT COLUMN: Procedures
        if (summary.getProcedureData() != null && !summary.getProcedureData().isEmpty()) {
            Table proceduresTable = new Table(UnitValue.createPercentArray(new float[]{100})).useAllAvailableWidth();
            boolean alternate = false; // Track background color toggle
            for (ProcedureData procedure : summary.getProcedureData()) {
                Paragraph procedureParagraph = new Paragraph();
                procedureParagraph.add(createBoldText("Procedure: ")).add(safeValue(procedure.getProcedure()) + "\n");
                procedureParagraph.add(createBoldText("Date Performed: ")).add(safeValue(procedure.getDatePerformed()) + "\n");
                procedureParagraph.add(createBoldText("Notes: ")).add(safeValue(procedure.getNote()) + "\n");

                Cell procedureCell = new Cell().add(procedureParagraph)
                        .setBorder(new SolidBorder(LIGHT_GRAY_COLOR, 1))
                        .setBackgroundColor(alternate ? LIGHT_GRAY_COLOR : WHITE_COLOR); // Alternate background color
                proceduresTable.addCell(procedureCell);

                alternate = !alternate; // Toggle color for the next row
            }
            twoColumnTable.addCell(new Cell().add(proceduresTable).setBorder(Border.NO_BORDER));
        } else {
            twoColumnTable.addCell(createEmptyCell(1, 1, false).setBorder(Border.NO_BORDER)); // No Procedures
        }

        // Add the two-column table to the document
        document.add(twoColumnTable);
    }

    private void generateMedicationsAllergiesSection(PatientSummaryResponse summary, Document document) {
        // Header for Medications and Allergies
        Table headerTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();
        headerTable.addCell(createCell("Medications", true).setBorder(Border.NO_BORDER));
        headerTable.addCell(createCell("", false).setBorder(Border.NO_BORDER)); // Spacer
        headerTable.addCell(createCell("Allergies & Intolerances", true).setBorder(Border.NO_BORDER));
        document.add(headerTable);

        addVerticalSpace(document);

        // Create a two-column layout for Medications and Allergies
        Table twoColumnTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();

        // LEFT COLUMN: Medications
        if (summary.getMedicationData() != null && summary.getMedicationData().getMedicationStatementList() != null) {
            Table medicationsTable = new Table(UnitValue.createPercentArray(new float[]{100})).useAllAvailableWidth();
            boolean alternate = false; // Track background color toggle
            for (MedicationStatementData medication : summary.getMedicationData().getMedicationStatementList()) {
                Paragraph medicationParagraph = new Paragraph();
                medicationParagraph.add(createBoldText("Medication: ")).add(safeValue(medication.getMedication()) + "\n");
                medicationParagraph.add(createBoldText("Dose: ")).add(safeValue(medication.getDose()) + "\n");
                medicationParagraph.add(createBoldText("Unit: ")).add(safeValue(medication.getUnit()) + "\n");
                medicationParagraph.add(createBoldText("Frequency: ")).add(safeValue(medication.getFrequency()) + "\n");
                medicationParagraph.add(createBoldText("PRN: ")).add((medication.isPrn() ? "Yes" : "No") + "\n");
                medicationParagraph.add(createBoldText("Start Date: ")).add(safeValue(medication.getStartDate()) + "\n");
                medicationParagraph.add(createBoldText("End Date: ")).add(safeValue(medication.getEndDate()) + "\n");

                Cell medicationCell = new Cell().add(medicationParagraph)
                        .setBorder(new SolidBorder(LIGHT_GRAY_COLOR, 1))
                        .setBackgroundColor(alternate ? LIGHT_GRAY_COLOR : WHITE_COLOR); // Alternate background color
                medicationsTable.addCell(medicationCell);

                alternate = !alternate; // Toggle color for the next row
            }

            // Add the medications table to the left column
            twoColumnTable.addCell(new Cell().add(medicationsTable).setBorder(Border.NO_BORDER));
        } else {
            twoColumnTable.addCell(createEmptyCell(1, 1, false).setBorder(Border.NO_BORDER)); // No Medications
        }

        // Spacer between columns
        twoColumnTable.addCell(createCell("", false).setBorder(Border.NO_BORDER));

        // RIGHT COLUMN: Allergies & Intolerances
        if (summary.getAllergiesIntoleranceData() != null && !summary.getAllergiesIntoleranceData().isEmpty()) {
            Table allergiesTable = new Table(UnitValue.createPercentArray(new float[]{100})).useAllAvailableWidth();
            boolean alternate = false; // Track background color toggle
            for (AllergiesIntoleranceData allergy : summary.getAllergiesIntoleranceData()) {
                Paragraph allergyParagraph = new Paragraph();
                allergyParagraph.add(createBoldText("Allergen: ")).add(safeValue(allergy.getAllergen()) + "\n");
                allergyParagraph.add(createBoldText("Reaction: ")).add(safeValue(allergy.getReaction()) + "\n");
                allergyParagraph.add(createBoldText("Date Identified: ")).add(safeValue(allergy.getDateIdentified()) + "\n");

                Cell allergyCell = new Cell().add(allergyParagraph)
                        .setBorder(new SolidBorder(LIGHT_GRAY_COLOR, 1))
                        .setBackgroundColor(alternate ? LIGHT_GRAY_COLOR : WHITE_COLOR); // Alternate background color
                allergiesTable.addCell(allergyCell);

                alternate = !alternate; // Toggle color for the next row
            }

            // Add the allergies table to the right column
            twoColumnTable.addCell(new Cell().add(allergiesTable).setBorder(Border.NO_BORDER));
        } else {
            twoColumnTable.addCell(createEmptyCell(1, 1, false).setBorder(Border.NO_BORDER)); // No Allergies
        }

        // Add the two-column table to the document
        document.add(twoColumnTable);
    }

    // Helper method to add vertical space between sections
    private void addVerticalSpace(Document document) {
        Paragraph space = new Paragraph(" ").setPaddingTop(10).setBackgroundColor(WHITE_COLOR);  // White background
        document.add(space);
    }

    private void addPatientPractitionerVerticalSpace(Document document) {
        Paragraph space = new Paragraph(" ").setPaddingTop(40).setBackgroundColor(WHITE_COLOR);  // White background
        document.add(space);
    }

    private Paragraph generatePractitionerParagraph(PractitionerData practitionerData) {
        Paragraph paragraph = new Paragraph();

        paragraph.add(createBoldText("Practitioner Name: "))
                .add(safeValue(practitionerData.getFirstName()) + " " + safeValue(practitionerData.getLastName()) + "\n");
        paragraph.add(createBoldText("MSP: "))
                .add(safeValue(practitionerData.getMsp()) + "\n");
        paragraph.add(createBoldText("Qualification: "))
                .add(safeValue(practitionerData.getQualification().getDisplay()) + "\n");
        paragraph.add(createBoldText("Phone: "))
                .add(safeValue(practitionerData.getPhone()) + "\n");
        paragraph.add(createBoldText("Alternate Phone: "))
                .add(safeValue(practitionerData.getAlternatePhone()) + "\n");
        paragraph.add(createBoldText("Address: "))
                .add(safeValue(String.join(", ",
                        practitionerData.getAddressLine(),
                        practitionerData.getCity(),
                        practitionerData.getState(),
                        practitionerData.getPostalCode(),
                        practitionerData.getCountry())) + "\n");
        paragraph.add(createBoldText("Fax: "))
                .add(safeValue(practitionerData.getFax()) + "\n");

        if (!practitionerData.isPrimaryCareProvider()) {
            paragraph.add(createBoldText("Most Responsible Provider: "))
                    .add(safeValue(practitionerData.getMrpName()) + "\n");
        } else {
            paragraph.add(createBoldText("Most Responsible Provider: "))
                    .add("Yes\n");
        }

        return paragraph;
    }

    private Paragraph generatePatientParagraph(PatientDemographicData demographicData) {
        Paragraph paragraph = new Paragraph();

        paragraph.add(createBoldText("Patient Name: "))
                .add(safeValue(demographicData.getFirstName()) + " " + safeValue(demographicData.getLastName()) + "\n");
        paragraph.add(createBoldText("DOB: "))
                .add(safeValue(demographicData.getDob()) + "\n");
        paragraph.add(createBoldText("Gender: "))
                .add(safeValue(demographicData.getGender()) + "\n");
        paragraph.add(createBoldText("Gender Identity: "))
                .add(safeValue(demographicData.getGenderIdentity()) + "\n");
        paragraph.add(createBoldText("Personal Health Number: "))
                .add(safeValue(demographicData.getHealthNumber()) + "\n");
        paragraph.add(createBoldText("Cell Phone: "))
                .add(safeValue(demographicData.getCellPhone()) + "\n");
        paragraph.add(createBoldText("Home Phone: "))
                .add(safeValue(demographicData.getHomePhone()) + "\n");
        paragraph.add(createBoldText("Email: "))
                .add(safeValue(demographicData.getEmail()) + "\n");
        paragraph.add(createBoldText("Preferred Language: "))
                .add(safeValue(demographicData.getPreferredLanguage()) + "\n");
        paragraph.add(createBoldText("Interpreter Needed: "))
                .add((demographicData.isInterpreterNeeded() ? "Yes" : "No") + "\n");
        paragraph.add(createBoldText("Address: "))
                .add(safeValue(String.join(", ",
                        demographicData.getAddressLine(),
                        demographicData.getCity(),
                        demographicData.getState(),
                        demographicData.getPostalCode(),
                        demographicData.getCountry())) + "\n");
        paragraph.add(createBoldText("Family Contact: "))
                .add(safeValue(demographicData.getFamilyContact()) + "\n");
        paragraph.add(createBoldText("Relationship: "))
                .add(safeValue(demographicData.getRelationship()) + "\n");
        paragraph.add(createBoldText("Family Phone: "))
                .add(safeValue(demographicData.getFamilyPhone()) + "\n");
        paragraph.add(createBoldText("Notes: "))
                .add(safeValue(demographicData.getNotes()));

        return paragraph;
    }

}
