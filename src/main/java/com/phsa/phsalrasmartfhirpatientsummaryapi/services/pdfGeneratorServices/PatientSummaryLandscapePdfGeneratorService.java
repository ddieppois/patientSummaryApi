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
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.properties.TextAlignment;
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
        String patientNameTitle = "\n\nPatient Summary for " + summary.getPatientDemographicData().getFirstName()
                + " " + summary.getPatientDemographicData().getLastName() + " #" + summary.getPatientId();
        String logoPath = "src/main/resources/static/phsaLogo.png";
        document.add(createMainSectionHeader(patientNameTitle, logoPath));
        addVerticalSpace(document);

        generatePatientPractitionerSection(summary, document);
        addPatientPractitionerVerticalSpace(document);

        generateOrganizationClinicalStatusDirectivesSection(summary, document);
        generateOrganizationSocialHistorySection(summary, document);
        addVerticalSpace(document);

        generateProblemsProceduresSection(summary, document);
        addVerticalSpace(document);

        generateMedicationsAllergiesSection(summary, document);
        addVerticalSpace(document);
        generateImmunizationAndAdditionalInfoSection(summary, document);

        document.close();
        return byteArrayOutputStream.toByteArray();
    }

    private void generateOrganizationClinicalStatusDirectivesSection(PatientSummaryResponse summary, Document document) {
        // Create the headers for Organization and Clinical Status/Directives
        Table headerTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();
        headerTable.addCell(createCell("Organization Information", true).setBorder(Border.NO_BORDER));
        headerTable.addCell(createCell("", false).setBorder(Border.NO_BORDER)); // Spacer
        headerTable.addCell(createCell("Clinical Status & Advanced Directives", true).setBorder(Border.NO_BORDER));
        document.add(headerTable);

        addVerticalSpace(document);

        // Create a two-column layout
        Table twoColumnTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();

        // LEFT COLUMN: Organization Information
        if (summary.getOrganizationData() != null) {
            OrganizationData organization = summary.getOrganizationData();
            Paragraph organizationParagraph = new Paragraph();
            organizationParagraph.add(createBoldText("Name: ")).add(safeValue(organization.getName()) + "\n");
            organizationParagraph.add(createBoldText("Type: ")).add(safeValue(organization.getTypeOfOrganization()) + "\n");
            organizationParagraph.add(createBoldText("Phone: ")).add(safeValue(organization.getPhone()) + "\n");
            organizationParagraph.add(createBoldText("Email: ")).add(safeValue(organization.getEmail()) + "\n");
            organizationParagraph.add(createBoldText("Address: "))
                    .add(safeValue(String.join(", ",
                            organization.getAddressLine(),
                            organization.getCity(),
                            organization.getState(),
                            organization.getPostalCode(),
                            organization.getCountry())) + "\n");
            organizationParagraph.add(createBoldText("Notes: ")).add(safeValue(organization.getNotes()) + "\n");

            twoColumnTable.addCell(new Cell().add(organizationParagraph).setBorder(new SolidBorder(LIGHT_GRAY_COLOR, 1)));
        } else {
            twoColumnTable.addCell(createEmptyCell(1, 1, false).setBorder(Border.NO_BORDER)); // No Organization Data
        }

        // RIGHT COLUMN: Clinical Status and Directives
        Table rightColumnTable = new Table(UnitValue.createPercentArray(new float[]{100})).useAllAvailableWidth();

        // Current Clinical Status Section
        if (summary.getCurrentClinicalStatusData() != null && !summary.getCurrentClinicalStatusData().isEmpty()) {
            // Current Clinical Status Header
            rightColumnTable.addCell(createCell("Current Clinical Status", true).setBorder(Border.NO_BORDER));

            // Current Clinical Status Data
            for (CurrentClinicalStatusData clinicalStatus : summary.getCurrentClinicalStatusData()) {
                Paragraph clinicalStatusParagraph = new Paragraph();
                clinicalStatusParagraph.add(safeValue(clinicalStatus.getNote()) + "\n");
                rightColumnTable.addCell(new Cell().add(clinicalStatusParagraph).setBorder(Border.NO_BORDER));
            }
        }

        // Advanced Directives Section
        if (summary.getAdvancedDirectivesData() != null) {
            // Advanced Directives Header
            rightColumnTable.addCell(createCell("Advanced Directives", true).setBorder(Border.NO_BORDER));

            // Advanced Directives Data
            Paragraph directivesParagraph = new Paragraph();
            directivesParagraph.add(safeValue(summary.getAdvancedDirectivesData()));
            rightColumnTable.addCell(new Cell().add(directivesParagraph).setBorder(Border.NO_BORDER));
        }

        twoColumnTable.addCell(new Cell().add(rightColumnTable).setBorder(new SolidBorder(LIGHT_GRAY_COLOR, 1)));

        // Add the table to the document
        document.add(twoColumnTable);
    }

    private void generateOrganizationSocialHistorySection(PatientSummaryResponse summary, Document document) {
        // Header for Organization and Social History
        Table headerTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();
        headerTable.addCell(createCell("Health Record Trustee Information", true).setBorder(Border.NO_BORDER));
        headerTable.addCell(createCell("", false).setBorder(Border.NO_BORDER)); // Spacer
        headerTable.addCell(createCell("Social History", true).setBorder(Border.NO_BORDER));
        headerTable.addCell(createSectionDescription(
                "Currently only specifications support Tobacco and Alcohol use. Free text content can include lifestyle risk factors or considerations to support care (e.g., living situations, occupation, community supports, use of other substances, etc.)."
        ));
        document.add(headerTable);

        addVerticalSpace(document);

        // Create a two-column layout for Organization and Social History
        Table twoColumnTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();

        // LEFT COLUMN: Organization Information
        if (summary.getOrganizationData() != null) {
            Table organizationTable = new Table(UnitValue.createPercentArray(new float[]{100})).useAllAvailableWidth();
            OrganizationData organizationData = summary.getOrganizationData();
            Paragraph organizationParagraph = new Paragraph();
            organizationParagraph.add(createBoldText("Name: ")).add(safeValue(organizationData.getName()) + "\n");
            organizationParagraph.add(createBoldText("Type: ")).add(safeValue(organizationData.getTypeOfOrganization()) + "\n");
            organizationParagraph.add(createBoldText("Phone: ")).add(safeValue(organizationData.getPhone()) + "\n");
            organizationParagraph.add(createBoldText("Email: ")).add(safeValue(organizationData.getEmail()) + "\n");
            organizationParagraph.add(createBoldText("Address: "))
                    .add(safeValue(String.join(", ",
                            organizationData.getAddressLine(),
                            organizationData.getCity(),
                            organizationData.getState(),
                            organizationData.getPostalCode(),
                            organizationData.getCountry())) + "\n");
            organizationParagraph.add(createBoldText("Notes: ")).add(safeValue(organizationData.getNotes()) + "\n");

            organizationTable.addCell(new Cell().add(organizationParagraph)
                    .setBorder(new SolidBorder(LIGHT_GRAY_COLOR, 1))
                    .setBackgroundColor(WHITE_COLOR));
            twoColumnTable.addCell(new Cell().add(organizationTable).setBorder(Border.NO_BORDER));
        } else {
            twoColumnTable.addCell(createEmptyCell(1, 1, false).setBorder(Border.NO_BORDER)); // No Organization Data
        }

        // Spacer between columns
        twoColumnTable.addCell(createCell("", false).setBorder(Border.NO_BORDER));

        // RIGHT COLUMN: Social History
        if (summary.getSocialHistoryData() != null && !summary.getSocialHistoryData().isEmpty()) {
            Table socialHistoryTable = new Table(UnitValue.createPercentArray(new float[]{100})).useAllAvailableWidth();
            boolean alternate = false; // Track background color toggle
            for (SocialHistoryData socialHistory : summary.getSocialHistoryData()) {
                Paragraph socialHistoryParagraph = new Paragraph();
                socialHistoryParagraph.add(createBoldText("Text: ")).add(safeValue(socialHistory.getText()) + "\n");
                socialHistoryParagraph.add(createBoldText("Note: ")).add(safeValue(socialHistory.getNote()) + "\n");

                Cell socialHistoryCell = new Cell().add(socialHistoryParagraph)
                        .setBorder(new SolidBorder(LIGHT_GRAY_COLOR, 1))
                        .setBackgroundColor(alternate ? LIGHT_GRAY_COLOR : WHITE_COLOR); // Alternate background color
                socialHistoryTable.addCell(socialHistoryCell);

                alternate = !alternate; // Toggle color for the next row
            }

            twoColumnTable.addCell(new Cell().add(socialHistoryTable).setBorder(Border.NO_BORDER));
        } else {
            twoColumnTable.addCell(createEmptyCell(1, 1, false).setBorder(Border.NO_BORDER)); // No Social History
        }

        // Add the two-column table to the document
        document.add(twoColumnTable);
    }

    // Generate a standalone Immunization section
    private void generateImmunizationAndAdditionalInfoSection(PatientSummaryResponse summary, Document document) {
        // Header for the Immunization section and Additional Info section
        Table headerTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();
        headerTable.addCell(createCell("Immunization", true).setBorder(Border.NO_BORDER));  // Left header for Immunization
        headerTable.addCell(createCell("", false).setBorder(Border.NO_BORDER));  // Spacer
        headerTable.addCell(createCell("Additional Information", true).setBorder(Border.NO_BORDER));  // Right header for Additional Info
        document.add(headerTable);

        addVerticalSpace(document);

        // Create a two-column layout for Immunization and Additional Info
        Table twoColumnTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();

        // LEFT COLUMN: Immunizations
        if (summary.getImmunizationData() != null && !summary.getImmunizationData().isEmpty()) {
            Table immunizationTable = new Table(UnitValue.createPercentArray(new float[]{100})).useAllAvailableWidth();
            boolean alternate = false; // Track background color toggle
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
            twoColumnTable.addCell(new Cell().add(immunizationTable).setBorder(Border.NO_BORDER));
        } else {
            twoColumnTable.addCell(createEmptyCell(1, 1, false).setBorder(Border.NO_BORDER)); // No Immunizations
        }

        // Spacer between columns
        twoColumnTable.addCell(createCell("", false).setBorder(Border.NO_BORDER));

        // RIGHT COLUMN: Additional Information
        Table additionalInfoTable = new Table(UnitValue.createPercentArray(new float[]{100})).useAllAvailableWidth();

        // Family History
        if (summary.getFamilyHistoryData() != null) {
            Paragraph familyHistoryParagraph = new Paragraph();
            familyHistoryParagraph.add(createBoldText("Family History: "))
                    .add(safeValue(summary.getFamilyHistoryData()) + "\n");
            additionalInfoTable.addCell(new Cell().add(familyHistoryParagraph).setBorder(new SolidBorder(LIGHT_GRAY_COLOR, 1)));
        }

        // Advanced Directives
        if (summary.getAdvancedDirectivesData() != null) {
            Paragraph advancedDirectivesParagraph = new Paragraph();
            advancedDirectivesParagraph.add(createBoldText("Advanced Directives: "))
                    .add(safeValue(summary.getAdvancedDirectivesData()) + "\n");
            additionalInfoTable.addCell(new Cell().add(advancedDirectivesParagraph).setBorder(new SolidBorder(LIGHT_GRAY_COLOR, 1)));
        }

        // Current Clinical Status
        if (summary.getCurrentClinicalStatusData() != null && !summary.getCurrentClinicalStatusData().isEmpty()) {
            Paragraph clinicalStatusParagraph = new Paragraph();
            clinicalStatusParagraph.add(createBoldText("Current Clinical Status: "));
            for (CurrentClinicalStatusData clinicalStatus : summary.getCurrentClinicalStatusData()) {
                clinicalStatusParagraph.add(safeValue(clinicalStatus.getNote()) + "\n");
            }
            additionalInfoTable.addCell(new Cell().add(clinicalStatusParagraph).setBorder(new SolidBorder(LIGHT_GRAY_COLOR, 1)));
        } else {
            // Add placeholder if no additional info
            additionalInfoTable.addCell(new Cell().add(new Paragraph("No additional information available"))
                    .setBorder(Border.NO_BORDER));
        }

        twoColumnTable.addCell(new Cell().add(additionalInfoTable).setBorder(Border.NO_BORDER));

        // Add the two-column table to the document
        document.add(twoColumnTable);
    }

    private void generatePatientPractitionerSection(PatientSummaryResponse summary, Document document) {
        // Create the headers for the section
        Table headerTable = new Table(UnitValue.createPercentArray(new float[]{47.5f, 5f, 47.5f})).useAllAvailableWidth();
        headerTable.addCell(createCell("Patient Information", true).setBorder(Border.NO_BORDER));
        headerTable.addCell(createCell("", false).setBorder(Border.NO_BORDER)); // Spacer
        headerTable.addCell(createCell("Provider/Source Information", true).setBorder(Border.NO_BORDER));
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
        headerTable.addCell(createSectionDescription(
                "List of clinical conditions, problems, diagnoses, or other events, situations, issues, or clinical concepts that have/had risen to a level of concern. Can include the name of other clinicians (e.g., specialists) involved in addressing the problem in the free text section."
        ));
        headerTable.addCell(createCell("", false).setBorder(Border.NO_BORDER)); // Spacer
        headerTable.addCell(createSectionDescription(
                "A description of the patient's past procedures pertinent to the summary. Can include the name of the specialist who performed the procedure in the free text section."
        ));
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
        headerTable.addCell(createCell("Prescribed Medications (from EMR), please validate with patient", true).setBorder(Border.NO_BORDER));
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
