package com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGeneratorServices;

import com.itextpdf.io.source.ByteArrayOutputStream;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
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
        headerTable.addCell(createCell("", false).setBorder(Border.NO_BORDER).setBackgroundColor(WHITE_COLOR));  // Spacer
        headerTable.addCell(createCell("", false).setBorder(Border.NO_BORDER));  // Right header (empty)

        document.add(headerTable);

        // Add vertical space between headers and the Immunization section content
        addVerticalSpace(document);

        // Create a two-column table layout with spacing for Immunization
        Table immunizationTableLayout = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();

        // LEFT COLUMN: Immunization data
        if (summary.getImmunizationData() != null && !summary.getImmunizationData().isEmpty()) {
            Table immunizationTable = new Table(UnitValue.createPercentArray(new float[]{50, 50})).useAllAvailableWidth();  // Two columns for agent and date

            // Table headers for Immunization section
            immunizationTable.addCell(createCell("Agent", true));
            immunizationTable.addCell(createCell("Date Administered", true));

            // Populate immunization data
            for (ImmunizationData immunization : summary.getImmunizationData()) {
                immunizationTable.addCell(createCell(immunization.getAgent(), false));
                immunizationTable.addCell(createCell(immunization.getDateAdministered() != null ? immunization.getDateAdministered().toString() : "", false));
            }

            immunizationTableLayout.addCell(new Cell().add(immunizationTable).setBorder(Border.NO_BORDER));  // Add Immunization table to left column
        } else {
            // If no data, leave an empty cell on the left side
            immunizationTableLayout.addCell(createEmptyCell(1, 1, false).setBorder(Border.NO_BORDER));
        }

        // MIDDLE COLUMN: Spacer (empty cell)
        immunizationTableLayout.addCell(createCell("", false).setBorder(Border.NO_BORDER).setBackgroundColor(WHITE_COLOR));

        // RIGHT COLUMN: Empty (for balance in layout)
        immunizationTableLayout.addCell(createEmptyCell(1, 1, false).setBorder(Border.NO_BORDER));

        // Add the Immunization table layout to the document
        document.add(immunizationTableLayout);
    }

    // Generate Patient and Practitioner sections side by side using two individual tables in one row
    private void generatePatientPractitionerSection(PatientSummaryResponse summary, Document document) {
        // Headers for each section
        Table headerTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();
        headerTable.addCell(createCell("Patient Information", true).setBorder(Border.NO_BORDER));  // Left header
        headerTable.addCell(createCell("", false).setBorder(Border.NO_BORDER).setBackgroundColor(WHITE_COLOR));  // Space between headers
        headerTable.addCell(createCell("Practitioner Information", true).setBorder(Border.NO_BORDER));  // Right header
        document.add(headerTable);

        // Add vertical space between headers and sections
        addVerticalSpace(document);

        // Create a table with two columns (side by side)
        Table twoColumnTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();

        // Left section: Patient Information (in its own table within the first column)
        String patientContent = getPatientSectionContent(summary.getPatientDemographicData());
        if (!patientContent.isEmpty()) {
            Table patientTable = new Table(UnitValue.createPercentArray(new float[]{100})).useAllAvailableWidth();  // Single column table for Patient Information
            patientTable.addCell(createCell(patientContent, false));  // Add patient content
            twoColumnTable.addCell(new Cell().add(patientTable).setBorder(Border.NO_BORDER));  // Add Patient table to the first column
        } else {
            twoColumnTable.addCell(createEmptyCell(1, 1, false).setBorder(Border.NO_BORDER));  // Empty space if no data
        }

        // Add space between the sections (White space column between Patient and Practitioner)
        twoColumnTable.addCell(createCell("", false).setBorder(Border.NO_BORDER).setBackgroundColor(WHITE_COLOR));  // White space

        // Right section: Practitioner Information (in its own table within the second column)
        String practitionerContent = getPractitionerSectionContent(summary.getPractitionerData());
        if (!practitionerContent.isEmpty()) {
            Table practitionerTable = new Table(UnitValue.createPercentArray(new float[]{100})).useAllAvailableWidth();  // Single column table for Practitioner Information
            practitionerTable.addCell(createCell(practitionerContent, false));  // Add practitioner content
            twoColumnTable.addCell(new Cell().add(practitionerTable).setBorder(Border.NO_BORDER));  // Add Practitioner table to the second column
        } else {
            twoColumnTable.addCell(createEmptyCell(1, 1, false).setBorder(Border.NO_BORDER));  // Empty space if no data
        }

        // Add the table to the document
        document.add(twoColumnTable);
    }

    // Generate Problems and Procedures sections side by side with headers and space between
    private void generateProblemsProceduresSection(PatientSummaryResponse summary, Document document) {
        // Headers for each section (Problems and Procedures)
        Table headerTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();
        headerTable.addCell(createCell("Problems", true).setBorder(Border.NO_BORDER));  // Left header (Problems)
        headerTable.addCell(createCell("", false).setBorder(Border.NO_BORDER).setBackgroundColor(WHITE_COLOR));  // Space between headers
        headerTable.addCell(createCell("Procedures", true).setBorder(Border.NO_BORDER));  // Right header (Procedures)
        document.add(headerTable);

        // Add vertical space between headers and sections
        addVerticalSpace(document);

        // Create a table with two columns and 5% space between them for Problems (left) and Procedures (right)
        Table twoColumnTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();

        // LEFT COLUMN: Problems (split into Active and Inactive Problems)
        Cell problemsSubSections = createProblemsSubSections(summary, document);
        if (!problemsSubSections.isEmpty()) {
            twoColumnTable.addCell(problemsSubSections);
        } else {
            twoColumnTable.addCell(createEmptyCell(1, 1, false).setBorder(Border.NO_BORDER));  // Empty space if no data
        }

        // Add space between the sections
        twoColumnTable.addCell(createCell("", false).setBorder(Border.NO_BORDER).setBackgroundColor(WHITE_COLOR));  // White space

        // RIGHT COLUMN: Procedures
        String proceduresContent = getProceduresSectionContent(summary.getProcedureData());
        if (!proceduresContent.isEmpty()) {
            twoColumnTable.addCell(createCell(proceduresContent, false));
        } else {
            twoColumnTable.addCell(createEmptyCell(1, 1, false).setBorder(Border.NO_BORDER));  // Empty space if no data
        }

        // Add the table to the document
        document.add(twoColumnTable);
    }

    // Create Problems Subsections (Active and Inactive)
    private Cell createProblemsSubSections(PatientSummaryResponse summary, Document document) {
        Cell problemsCell = new Cell().setBorder(Border.NO_BORDER);

        // Separate problems into active and inactive lists
        List<ProblemData> activeProblems = new ArrayList<>();
        List<ProblemData> inactiveProblems = new ArrayList<>();

        if (summary.getProblemData() != null) {
            for (ProblemData problem : summary.getProblemData()) {
                if (problem.isActive()) {
                    activeProblems.add(problem);
                } else {
                    inactiveProblems.add(problem);
                }
            }
        }

        // Active Problems Section
        if (!activeProblems.isEmpty()) {
            problemsCell.add(createSubSectionHeader("Active Problems", LIGHT_BLUE_COLOR));

            Table activeProblemsTable = createTable(2); // Two columns: Problem, Onset Date
            activeProblemsTable.addCell(createCell("Problem", true));
            activeProblemsTable.addCell(createCell("Onset Date", true));

            for (ProblemData problem : activeProblems) {
                activeProblemsTable.addCell(createCell(problem.getProblem(), false));
                activeProblemsTable.addCell(createCell(problem.getOnsetDate() != null ? problem.getOnsetDate().toString() : "", false));

                // Add the note below the problem
                activeProblemsTable.addCell(createEmptyCell(1, 2, false)
                        .add(safeParagraph(problem.getNote()))
                        .setBackgroundColor(LIGHT_YELLOW_COLOR));
            }

            problemsCell.add(activeProblemsTable);
        }

        // Inactive Problems Section
        if (!inactiveProblems.isEmpty()) {
            problemsCell.add(createSubSectionHeader("Inactive Problems", LIGHT_BLUE_COLOR));

            Table inactiveProblemsTable = createTable(2); // Two columns: Problem, Onset Date
            inactiveProblemsTable.addCell(createCell("Problem", true).setFontColor(GRAY_COLOR)); // Gray text for inactive
            inactiveProblemsTable.addCell(createCell("Onset Date", true).setFontColor(GRAY_COLOR));

            for (ProblemData problem : inactiveProblems) {
                inactiveProblemsTable.addCell(createCell(problem.getProblem(), false).setFontColor(GRAY_COLOR));
                inactiveProblemsTable.addCell(createCell(problem.getOnsetDate() != null ? problem.getOnsetDate().toString() : "", false).setFontColor(GRAY_COLOR));

                // Add the note below the problem with gray font
                inactiveProblemsTable.addCell(createEmptyCell(1, 2, false)
                        .add(safeParagraph(problem.getNote()))
                        .setBackgroundColor(LIGHT_YELLOW_COLOR)
                        .setFontColor(GRAY_COLOR));
            }

            problemsCell.add(inactiveProblemsTable);
        }

        return problemsCell;
    }

    // Generate Medications and Allergies sections side by side using two individual tables in one row
    private void generateMedicationsAllergiesSection(PatientSummaryResponse summary, Document document) {
        // Headers for each section
        Table headerTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();
        headerTable.addCell(createCell("Medications", true).setBorder(Border.NO_BORDER));  // Left header
        headerTable.addCell(createCell("", false).setBorder(Border.NO_BORDER).setBackgroundColor(WHITE_COLOR));  // Space between headers
        headerTable.addCell(createCell("Allergies & Intolerances", true).setBorder(Border.NO_BORDER));  // Right header
        document.add(headerTable);

        // Add vertical space between headers and sections
        addVerticalSpace(document);

        // Create a table with two columns (side by side)
        Table twoColumnTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();

        // Left section: Medications (in its own table within the first column)
        String medicationsContent = getMedicationSectionContent(summary.getMedicationData());
        if (!medicationsContent.isEmpty()) {
            Table medicationsTable = new Table(UnitValue.createPercentArray(new float[]{100})).useAllAvailableWidth();  // Single column table for Medications
            medicationsTable.addCell(createCell(medicationsContent, false));  // Add medications content
            twoColumnTable.addCell(new Cell().add(medicationsTable).setBorder(Border.NO_BORDER));  // Add Medications table to the first column
        } else {
            twoColumnTable.addCell(createEmptyCell(1, 1, false).setBorder(Border.NO_BORDER));  // Empty space if no data
        }

        // Add space between the sections (White space column between Medications and Allergies)
        twoColumnTable.addCell(createCell("", false).setBorder(Border.NO_BORDER).setBackgroundColor(WHITE_COLOR));  // White space

        // Right section: Allergies & Intolerances (in its own table within the second column)
        String allergiesContent = getAllergiesIntolerancesSectionContent(summary.getAllergiesIntoleranceData());
        if (!allergiesContent.isEmpty()) {
            Table allergiesTable = new Table(UnitValue.createPercentArray(new float[]{100})).useAllAvailableWidth();  // Single column table for Allergies
            allergiesTable.addCell(createCell(allergiesContent, false));  // Add allergies content
            twoColumnTable.addCell(new Cell().add(allergiesTable).setBorder(Border.NO_BORDER));  // Add Allergies table to the second column
        } else {
            twoColumnTable.addCell(createEmptyCell(1, 1, false).setBorder(Border.NO_BORDER));  // Empty space if no data
        }

        // Add the table to the document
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

    // Helper methods to extract content for each section, replacing null values with an empty string
    private String getPatientSectionContent(PatientDemographicData demographicData) {
        StringBuilder content = new StringBuilder();
        content.append("Patient Name: ").append(safeValue(demographicData.getFirstName())).append(" ").append(safeValue(demographicData.getLastName()));
        content.append("\nDOB: ").append(safeValue(demographicData.getDob()));
        content.append("\nGender: ").append(safeValue(demographicData.getGender()));
        content.append("\nGender Identity: ").append(safeValue(demographicData.getGenderIdentity()));
        content.append("\nPersonal Health Number: ").append(safeValue(demographicData.getHealthNumber()));
        content.append("\nCell Phone: ").append(safeValue(demographicData.getCellPhone()));
        content.append("\nHome Phone: ").append(safeValue(demographicData.getHomePhone()));
        content.append("\nEmail: ").append(safeValue(demographicData.getEmail()));
        content.append("\nPreferred Language: ").append(safeValue(demographicData.getPreferredLanguage()));
        content.append("\nInterpreter Needed: ").append(demographicData.isInterpreterNeeded() ? "Yes" : "No");
        content.append("\nAddress: ").append(safeValue(String.join(", ",
                demographicData.getAddressLine(),
                demographicData.getCity(),
                demographicData.getState(),
                demographicData.getPostalCode(),
                demographicData.getCountry())));
        content.append("\nFamily Contact: ").append(safeValue(demographicData.getFamilyContact()));
        content.append("\nRelationship: ").append(safeValue(demographicData.getRelationship()));
        content.append("\nFamily Phone: ").append(safeValue(demographicData.getFamilyPhone()));
        content.append("\nNotes: ").append(safeValue(demographicData.getNotes()));

        return content.toString();
    }

    private String getPractitionerSectionContent(PractitionerData practitionerData) {
        StringBuilder content = new StringBuilder();
        content.append("Practitioner Name: ").append(safeValue(practitionerData.getFirstName()))
                .append(" ").append(safeValue(practitionerData.getLastName()));
        content.append("\nMSP: ").append(safeValue(practitionerData.getMsp()));
        content.append("\nQualification: ").append(safeValue(practitionerData.getQualification()));
        content.append("\nPhone: ").append(safeValue(practitionerData.getPhone()));
        content.append("\nAlternate Phone: ").append(safeValue(practitionerData.getAlternatePhone()));

        if (!practitionerData.isPrimaryCareProvider()) {
            content.append("\nMost responsible provider: ").append(safeValue(practitionerData.getMrpName()));
        } else {
            content.append("\nIs most responsible provider: Yes");
        }

        // Address fields concatenation
        content.append("\nAddress: ")
                .append(safeValue(practitionerData.getAddressLine()));
        if (practitionerData.getCity() != null || practitionerData.getState() != null || practitionerData.getPostalCode() != null) {
            content.append(", ").append(safeValue(practitionerData.getCity()))
                    .append(", ").append(safeValue(practitionerData.getState()))
                    .append(" ").append(safeValue(practitionerData.getPostalCode()));
        }
        if (practitionerData.getCountry() != null) {
            content.append(", ").append(safeValue(practitionerData.getCountry()));
        }

        content.append("\nFax: ").append(safeValue(practitionerData.getFax()));

        return content.toString();
    }

    private String getProblemsSectionContent(List<ProblemData> problemDataList) {
        StringBuilder problemsSection = new StringBuilder();
        if (problemDataList != null) {
            for (ProblemData problem : problemDataList) {
                problemsSection.append("Problem: ").append(safeValue(problem.getProblem()))
                        .append("\nOnset Date: ").append(safeValue(problem.getOnsetDate()))
                        .append("\nActive: ").append(problem.isActive() ? "Yes" : "No")
                        .append("\nNotes: ").append(safeValue(problem.getNote()))
                        .append("\n\n");
            }
        }
        return problemsSection.toString();
    }

    private String getProceduresSectionContent(List<ProcedureData> procedureDataList) {
        StringBuilder proceduresSection = new StringBuilder();
        if (procedureDataList != null) {
            for (ProcedureData procedure : procedureDataList) {
                proceduresSection.append("Procedure: ").append(safeValue(procedure.getProcedure()))
                        .append("\nDate Performed: ").append(safeValue(procedure.getDatePerformed()))
                        .append("\nNotes: ").append(safeValue(procedure.getNote()))
                        .append("\n\n");
            }
        }
        return proceduresSection.toString();
    }

    private String getMedicationSectionContent(MedicationData medicationData) {
        StringBuilder medicationsSection = new StringBuilder();
        if (medicationData != null && medicationData.getMedicationStatementList() != null) {
            for (MedicationStatementData medication : medicationData.getMedicationStatementList()) {
                medicationsSection.append("Medication: ").append(safeValue(medication.getMedication()))
                        .append("\nDose: ").append(safeValue(medication.getDose()))
                        .append("\nUnit: ").append(safeValue(medication.getUnit()))
                        .append("\nFrequency: ").append(safeValue(medication.getFrequency()))
                        .append("\nPRN: ").append(medication.isPrn() ? "Yes" : "No")
                        .append("\nStart Date: ").append(safeValue(medication.getStartDate()))
                        .append("\nEnd Date: ").append(safeValue(medication.getEndDate()))
                        .append("\n\n");
            }
            medicationsSection.append("Notes: ").append(safeValue(medicationData.getNote()));
        }
        return medicationsSection.toString();
    }

    private String getAllergiesIntolerancesSectionContent(List<AllergiesIntoleranceData> allergiesIntoleranceDataList) {
        StringBuilder allergiesSection = new StringBuilder();
        if (allergiesIntoleranceDataList != null) {
            for (AllergiesIntoleranceData allergy : allergiesIntoleranceDataList) {
                allergiesSection.append("Allergen: ").append(safeValue(allergy.getAllergen()))
                        .append("\nReaction: ").append(safeValue(allergy.getReaction()))
                        .append("\nDate Identified: ").append(safeValue(allergy.getDateIdentified()))
                        .append("\n\n");
            }
        }
        return allergiesSection.toString();
    }

    private String safeValue(Object value) {
        return value != null ? value.toString() : "";
    }
}
