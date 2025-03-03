package com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGeneratorServices;

import com.itextpdf.io.source.ByteArrayOutputStream;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.*;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGeneratorServices.utils.PdfGeneratorHelper;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGeneratorServices.utils.PdfGeneratorHelper.*;

@Service
@Slf4j
public class PatientSummaryPortraitPdfGeneratorService implements PdfGenerator {

    public byte[] generatePdf(@NonNull PatientSummaryResponse summary) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        PdfWriter writer = new PdfWriter(byteArrayOutputStream);
        PdfDocument pdf = new PdfDocument(writer);
        Document document = new Document(pdf);

        // Add the section title
        document.add(createMainSectionHeader());
        document.add(new Paragraph("\n"));
        generatePatientSection(summary, document);
//        generateOrganizationSection(summary, document);
        generateCurrentClinicalStatusSection(summary, document);
        generateAdvancedDirectivesSection(summary, document);
        generateProblemsSection(summary, document);
        generateProcedureSection(summary, document);
        generateMedicationSection(summary, document);
        generateAllergiesIntolerancesSection(summary, document);
        generateSocialHistorySection(summary, document);
        generateFamilyHistorySection(summary, document);
        generateImmunizationSection(summary, document);
        generatePractitionerSection(summary, document);

        document.close();
        return byteArrayOutputStream.toByteArray();
    }

    private void generateImmunizationSection(PatientSummaryResponse summary, Document document) {
        List<ImmunizationData> immunizations = summary.getImmunizationData().getImmunizationDataList();
        if (immunizations != null && !immunizations.isEmpty()) {
            // Sort immunizations by dateAdministered in reverse chronological order
            immunizations.sort((i1, i2) -> {
                if (i1.getDateAdministered() == null && i2.getDateAdministered() == null) return 0;
                if (i1.getDateAdministered() == null) return 1;
                if (i2.getDateAdministered() == null) return -1;
                return i2.getDateAdministered().compareTo(i1.getDateAdministered());
            });

            document.add(createSectionHeader("Immunizations"));

            Table immunizationTable = createTable(3);
            immunizationTable.addCell(createCell("Agent", true));
            immunizationTable.addCell(createCell("Date Administered", true));
            immunizationTable.addCell(createCell("Source", true));

            for (ImmunizationData immunization : immunizations) {
                immunizationTable.addCell(createCell(immunization.getAgent(), false));
                immunizationTable.addCell(
                        createCell(
                                immunization.getDateAdministered() != null
                                        ? immunization.getDateAdministered().toString()
                                        : "N/A",
                                false
                        )
                );
                // "Source" logic unchanged
                immunizationTable.addCell(
                        createCell(
                                StringUtils.isEmpty(immunization.getImmunizationId()) ? "Provider" : "Panorama",
                                false
                        )
                );
            }

            document.add(immunizationTable);
        }
    }

    private void generateAllergiesIntolerancesSection(PatientSummaryResponse summary, Document document) {
        // Allergies & Intolerances
        if (summary.getAllergiesIntoleranceData() != null && !summary.getAllergiesIntoleranceData().isEmpty()) {
            document.add(createSectionHeader("Allergies & Intolerances"));

            Table allergyTable = createTable(3);

            allergyTable.addCell(createCell("Allergen", true));
            allergyTable.addCell(createCell("Reaction", true));
            allergyTable.addCell(createCell("Date Identified", true));

            for (AllergiesIntoleranceData allergy : summary.getAllergiesIntoleranceData()) {
                allergyTable.addCell(createCell(allergy.getAllergen(), false));
                allergyTable.addCell(createCell(allergy.getReaction(), false));
                allergyTable.addCell(createCell(allergy.getDateIdentified() != null ? allergy.getDateIdentified().toString() : "", false));
            }

            document.add(allergyTable);
        }
    }

    private void generateMedicationSection(PatientSummaryResponse summary, Document document) {
        MedicationData medicationData = summary.getMedicationData();
        if (medicationData == null || medicationData.getMedicationStatementList() == null || medicationData.getMedicationStatementList().isEmpty()) {
            return; // No medications
        }

        // Main Section Header
        document.add(createSectionHeader("Prescribed Medications (from EMR), please validate with patient"));

        // Separate medications into current/future and past based on endDate compared to today
        LocalDate today = LocalDate.now();
        List<MedicationStatementData> futureMeds = new ArrayList<>();
        List<MedicationStatementData> pastMeds = new ArrayList<>();

        for (MedicationStatementData med : medicationData.getMedicationStatementList()) {
            LocalDate endDate = med.getEndDate();
            // Current if no end date or endDate is today or later; Past if endDate is before today.
            if (endDate == null || !endDate.isBefore(today)) {
                futureMeds.add(med);
            } else {
                pastMeds.add(med);
            }
        }

        // Sort each group by Start Date in reverse chronological order
        futureMeds.sort(this::compareByStartDateDesc);
        pastMeds.sort(this::compareByStartDateDesc);

        // 1) Current Medications Section
        if (!futureMeds.isEmpty()) {
            document.add(createSubSectionHeader("Current Medications"));
            Table futureTable = createMedicationTableWithHeader(false);
            for (MedicationStatementData med : futureMeds) {
                addMedicationRow(futureTable, med, false);
            }
            document.add(futureTable);
            if (medicationData.isBlisterPack()) {
                Paragraph blisterParagraph = new Paragraph()
                        .add(createBoldText("Blister Pack: "))
                        .add("Yes");
                document.add(blisterParagraph);
            }
        }

        // 2) Past Medications Section (greyed out)
        if (!pastMeds.isEmpty()) {
            document.add(createSubSectionHeader("Past Medications"));
            Table pastTable = createMedicationTableWithHeader(true);
            for (MedicationStatementData med : pastMeds) {
                addMedicationRow(pastTable, med, true);
            }
            document.add(pastTable);
        }

        // 3) Single Note Field at the end of the medication section
        // Create a simple table with two columns: Label and Note.
        Table noteTable = createTable(2);
        Cell noteLabelCell = createCell("Notes", true);
        Cell noteValueCell = createEmptyCell(1, 1, false)
                .add(safeParagraph(medicationData.getNote()))
                .setBackgroundColor(LIGHT_GRAY_COLOR);
        noteTable.addCell(noteLabelCell);
        noteTable.addCell(noteValueCell);
        document.add(noteTable);
    }

    private void generateProcedureSection(PatientSummaryResponse summary, Document document) {
        // Procedures
        if (summary.getProcedureData() != null && !summary.getProcedureData().isEmpty()) {
            document.add(createSectionHeader("Procedures"));

            document.add(createSectionDescription(
                    "A description of the patient's past procedures pertinent to the summary. Can include the name of the specialist who performed the procedure in the free text section."
            ));

            // Sort procedures by Date Performed in reverse chronological order
            List<ProcedureData> sortedProcedures = new ArrayList<>(summary.getProcedureData());
            sortedProcedures.sort((p1, p2) -> {
                if (p1.getDatePerformed() == null && p2.getDatePerformed() == null) return 0;
                if (p1.getDatePerformed() == null) return 1;
                if (p2.getDatePerformed() == null) return -1;
                return p2.getDatePerformed().compareTo(p1.getDatePerformed()); // Reverse chronological order
            });

            Table procedureTable = createTable(3);

            procedureTable.addCell(createEmptyCell(1, 2, true).add(new Paragraph("Procedure and notes")));
            procedureTable.addCell(createCell("Date Performed", true));

            // Add sorted procedures to the table
            for (ProcedureData procedure : sortedProcedures) {
                procedureTable.addCell(createEmptyCell(1, 2, false).add(safeParagraph(procedure.getProcedure()).setFontSize(11)));
                procedureTable.addCell(createCell(procedure.getDatePerformed() != null ? procedure.getDatePerformed().toString() : "", false));

                procedureTable.addCell(createEmptyCell(1, 3, false)
                        .add(safeParagraph(procedure.getNote()).setFontSize(11))
                        .setBackgroundColor(LIGHT_GRAY_COLOR));
            }

            document.add(procedureTable);
        }
    }

    private void generateProblemsSection(PatientSummaryResponse summary, Document document) {
        // Problems
        if (summary.getProblemData() != null && !summary.getProblemData().isEmpty()) {
            document.add(createSectionHeader("Problems"));

            document.add(createSectionDescription(
                    "List of clinical conditions, problems, diagnoses, or other events, situations, issues, or clinical concepts that have/had risen to a level of concern. Can include the name of other clinicians (e.g., specialists) involved in addressing the problem in the free text section."
            ));

            // Separate problems into active and inactive lists
            List<ProblemData> activeProblems = new ArrayList<>();
            List<ProblemData> inactiveProblems = new ArrayList<>();

            for (ProblemData problem : summary.getProblemData()) {
                if (problem.isActive()) {
                    activeProblems.add(problem);
                } else {
                    inactiveProblems.add(problem);
                }
            }

            // Sort active and inactive problems by Onset Date (null dates go last, reverse order otherwise)
            activeProblems.sort((p1, p2) -> compareByOnsetDate(p1, p2));
            inactiveProblems.sort((p1, p2) -> compareByOnsetDate(p1, p2));

            // Active Problems Section
            if (!activeProblems.isEmpty()) {
                document.add(createSubSectionHeader("Active Problems"));

                Table activeProblemsTable = createTable(2); // Two columns: Problem, Onset Date

                activeProblemsTable.addCell(createCell("Problem", true));
                activeProblemsTable.addCell(createCell("Onset Date", true));

                for (ProblemData problem : activeProblems) {
                    activeProblemsTable.addCell(createCell(problem.getProblem(), false));
                    activeProblemsTable.addCell(createCell(problem.getOnsetDate() != null ? problem.getOnsetDate().toString() : "", false));

                    // Add the note below the problem
                    activeProblemsTable.addCell(createEmptyCell(1, 2, false)
                            .add(safeParagraph(problem.getNote()))
                            .setBackgroundColor(LIGHT_GRAY_COLOR));
                }

                document.add(activeProblemsTable);
            }

            // Inactive Problems Section
            if (!inactiveProblems.isEmpty()) {
                document.add(createSubSectionHeader("Inactive Problems"));

                Table inactiveProblemsTable = createTable(2); // Two columns: Problem, Onset Date

                inactiveProblemsTable.addCell(createCell("Problem", true).setFontColor(GRAY_COLOR)); // Gray text for inactive
                inactiveProblemsTable.addCell(createCell("Onset Date", true).setFontColor(GRAY_COLOR));

                for (ProblemData problem : inactiveProblems) {
                    inactiveProblemsTable.addCell(createCell(problem.getProblem(), false).setFontColor(GRAY_COLOR));
                    inactiveProblemsTable.addCell(createCell(problem.getOnsetDate() != null ? problem.getOnsetDate().toString() : "", false).setFontColor(GRAY_COLOR));

                    // Add the note below the problem with gray font
                    inactiveProblemsTable.addCell(createEmptyCell(1, 2, false)
                            .add(safeParagraph(problem.getNote()))
                            .setBackgroundColor(LIGHT_GRAY_COLOR)
                            .setFontColor(GRAY_COLOR));
                }

                document.add(inactiveProblemsTable);
            }
        }
    }

    // Comparator for sorting problems by Onset Date
    private int compareByOnsetDate(ProblemData p1, ProblemData p2) {
        if (p1.getOnsetDate() == null && p2.getOnsetDate() == null) return 0;
        if (p1.getOnsetDate() == null) return 1;
        if (p2.getOnsetDate() == null) return -1;
        return p2.getOnsetDate().compareTo(p1.getOnsetDate());
    }

    private void generatePractitionerSection(PatientSummaryResponse summary, Document document) {
        PractitionerData practitionerData = summary.getPractitionerData();

        if (practitionerData != null) {
            // Add Practitioner Information header
            document.add(createSectionHeader("Provider/Source Information"));

            // Create a table with two columns
            Table practitionerTable = new Table(UnitValue.createPercentArray(new float[]{50, 50})).useAllAvailableWidth();

            // LEFT COLUMN: Fields 1-6
            Paragraph leftColumn = new Paragraph();
            leftColumn.add(createBoldText("Last Name: ")).add(safeValue(practitionerData.getLastName()) + "\n");
            leftColumn.add(createBoldText("First Name: ")).add(safeValue(practitionerData.getFirstName()) + "\n");
            leftColumn.add(createBoldText("MSP: ")).add(safeValue(practitionerData.getMsp()) + "\n");
            leftColumn.add(createBoldText("Qualification: ")).add(safeValue(practitionerData.getQualification() != null ? practitionerData.getQualification().getDisplay() : "") + "\n");
            leftColumn.add(createBoldText("Phone: ")).add(safeValue(practitionerData.getPhone()) + "\n");
            leftColumn.add(createBoldText("Alternate Phone: ")).add(safeValue(practitionerData.getAlternatePhone()) + "\n");

            // Add left column to the table
            practitionerTable.addCell(new Cell().add(leftColumn).setBorder(Border.NO_BORDER).setTextAlignment(TextAlignment.LEFT));

            // RIGHT COLUMN: Fields 7-11
            Paragraph rightColumn = new Paragraph();
            if (!practitionerData.isPrimaryCareProvider()) {
                rightColumn.add(createBoldText("Most Responsible Provider Name: "))
                        .add(safeValue(practitionerData.getMrpName()) + "\n");
            } else {
                rightColumn.add(createBoldText("Is Most Responsible Provider: "))
                        .add("Yes\n");
            }

            // Address
            String combinedAddress = safeValue(practitionerData.getAddressLine())
                    + (practitionerData.getCity() != null ? ", " + safeValue(practitionerData.getCity()) : "")
                    + (practitionerData.getState() != null ? ", " + safeValue(practitionerData.getState()) : "")
                    + (practitionerData.getPostalCode() != null ? " " + safeValue(practitionerData.getPostalCode()) : "")
                    + (practitionerData.getCountry() != null ? ", " + safeValue(practitionerData.getCountry()) : "");
            rightColumn.add(createBoldText("Address: ")).add(combinedAddress + "\n");

            // Fax
            rightColumn.add(createBoldText("Fax: ")).add(safeValue(practitionerData.getFax()) + "\n");

            // Add right column to the table
            practitionerTable.addCell(new Cell().add(rightColumn).setBorder(Border.NO_BORDER).setTextAlignment(TextAlignment.LEFT));

            // Add the table to the document
            document.add(practitionerTable);
        }
    }

    private void generatePatientSection(PatientSummaryResponse summary, Document document) {
        PatientDemographicData demographicData = summary.getPatientDemographicData();

        if (demographicData != null) {
            // Create a table with two columns
            Table patientTable = new Table(UnitValue.createPercentArray(new float[]{50, 50})).useAllAvailableWidth();

            // LEFT COLUMN: Fields 1-9
            Paragraph leftColumn = new Paragraph();
            leftColumn.add(createBoldText("Last Name: ")).add(safeValue(demographicData.getLastName()) + "\n");
            leftColumn.add(createBoldText("First Name: ")).add(safeValue(demographicData.getFirstName()) + "\n");
            leftColumn.add(createBoldText("Name Used: ")).add(safeValue(demographicData.getNameUsed()) + "\n");
            leftColumn.add(createBoldText("Date of Birth: ")).add(safeValue(demographicData.getDob()) + "\n");
            leftColumn.add(createBoldText("Gender: ")).add(safeValue(demographicData.getGender()) + "\n");
            leftColumn.add(createBoldText("Gender Identity: ")).add(safeValue(demographicData.getGenderIdentity()) + "\n");
            leftColumn.add(createBoldText("Personal Health Number: ")).add(safeValue(demographicData.getHealthNumber()) + "\n");
            leftColumn.add(createBoldText("Cell Phone: ")).add(safeValue(demographicData.getCellPhone()) + "\n");
            leftColumn.add(createBoldText("Home Phone: ")).add(safeValue(demographicData.getHomePhone()) + "\n");

            // Add left column to the table
            patientTable.addCell(new Cell()
                    .add(leftColumn)
                    .setBorder(Border.NO_BORDER)
                    .setBorderRight(new SolidBorder(1))
                    .setBorderBottom(new SolidBorder(1))
                    .setTextAlignment(TextAlignment.LEFT));

            // RIGHT COLUMN: Fields 10-17
            Paragraph rightColumn = new Paragraph();
            rightColumn.add(createBoldText("Preferred Language: ")).add(safeValue(demographicData.getPreferredLanguage()) + "\n");
            rightColumn.add(createBoldText("Interpreter Needed: ")).add(demographicData.isInterpreterNeeded() ? "Yes" : "No" + "\n");
            rightColumn.add(createBoldText("Email: ")).add(safeValue(demographicData.getEmail()) + "\n");
            rightColumn.add(createBoldText("Address: ")).add(safeValue(String.join(", ",
                    demographicData.getAddressLine(),
                    demographicData.getCity(),
                    demographicData.getState(),
                    demographicData.getPostalCode(),
                    demographicData.getCountry())) + "\n");
            rightColumn.add(createBoldText("Family Contact: ")).add(safeValue(demographicData.getFamilyContact()) + "\n");
            rightColumn.add(createBoldText("Relationship: ")).add(safeValue(demographicData.getRelationship()) + "\n");
            rightColumn.add(createBoldText("Family Phone: ")).add(safeValue(demographicData.getFamilyPhone()) + "\n");
            rightColumn.add(createBoldText("Notes: ")).add(safeValue(demographicData.getNotes()) + "\n");

            // Add right column to the table
            patientTable.addCell(new Cell()
                    .add(rightColumn)
                    .setBorder(Border.NO_BORDER)
                    .setBorderBottom(new SolidBorder(1))
                    .setBorderLeft(new SolidBorder(1))
                    .setTextAlignment(TextAlignment.LEFT));

            // Add the table to the document
            document.add(patientTable);
        }
    }

    // Organization Section
    private void generateOrganizationSection(PatientSummaryResponse summary, Document document) {
        OrganizationData organizationData = summary.getOrganizationData();
        if (organizationData != null) {
            document.add(createSectionHeader("Health Record Trustee Information"));

            Paragraph organizationParagraph = new Paragraph();
            organizationParagraph.add(createBoldText("Name: ")).add(safeValue(organizationData.getName()) + "\n");
            organizationParagraph.add(createBoldText("Type: ")).add(safeValue(organizationData.getTypeOfOrganization()) + "\n");
            organizationParagraph.add(createBoldText("Phone: ")).add(safeValue(organizationData.getPhone()) + "\n");
            organizationParagraph.add(createBoldText("Email: ")).add(safeValue(organizationData.getEmail()) + "\n");
            organizationParagraph.add(createBoldText("Address: ")).add(safeValue(String.join(", ",
                    organizationData.getAddressLine(),
                    organizationData.getCity(),
                    organizationData.getState(),
                    organizationData.getPostalCode(),
                    organizationData.getCountry())) + "\n");
            organizationParagraph.add(createBoldText("Notes: ")).add(safeValue(organizationData.getNotes()) + "\n");

            document.add(organizationParagraph);
        }
    }

    // Social History Section
    private void generateSocialHistorySection(PatientSummaryResponse summary, Document document) {
        List<SocialHistoryData> socialHistoryData = summary.getSocialHistoryData();
        if (socialHistoryData != null && !socialHistoryData.isEmpty()) {
            // Add Social History header
            document.add(createSectionHeader("Social History"));

            // Add section description
            document.add(createSectionDescription(
                    "Currently only specifications support Tobacco and Alcohol use. Free text content can include lifestyle risk factors or considerations to support care (e.g., living situations, occupation, community supports, use of other substances, etc.)."
            ));

            // Add social history data
            for (SocialHistoryData data : socialHistoryData) {
                Paragraph socialHistoryParagraph = new Paragraph();

                // Add the type display in bold, followed by text and note
                socialHistoryParagraph.add(createBoldText(data.getSocialHistoryType().getDisplay() + ": \n"))
                        .add(safeValue(data.getText()) + "\n");

                document.add(socialHistoryParagraph);
            }
        }
    }

    // Family History Section
    private void generateFamilyHistorySection(PatientSummaryResponse summary, Document document) {
        if (summary.getFamilyHistoryData() != null) {
            // Add Family History header
            document.add(createSectionHeader("Family History"));

            // Add Family History content
            Paragraph familyHistoryParagraph = new Paragraph();
            familyHistoryParagraph.add(safeValue(summary.getFamilyHistoryData()) + "\n");

            document.add(familyHistoryParagraph);
        }
    }

    // Advanced Directives Section
    private void generateAdvancedDirectivesSection(PatientSummaryResponse summary, Document document) {
        // Add Advanced Directives header
        document.add(createSectionHeader("Advanced Directives"));
        document.add(createSectionDescription(
                "List of clinical conditions, problems, diagnoses or other events, situations, issues, or clinical concepts that have/had risen to a level of concern. Can include the name of other clinicians (e.g., specialists) involved in addressing problems in the free text section."
        ));
        if (summary.getAdvancedDirectivesData() != null && !summary.getAdvancedDirectivesData().isEmpty()) {
            // Add Advanced Directives content
            Paragraph advancedDirectivesParagraph = new Paragraph();
            advancedDirectivesParagraph
                    .add(safeValue(summary.getAdvancedDirectivesData()) + "\n");

            document.add(advancedDirectivesParagraph);
        } else {
            document.add(new Paragraph("No values"));
        }
    }

    // Current Clinical Status Section
    private void generateCurrentClinicalStatusSection(PatientSummaryResponse summary, Document document) {
        List<CurrentClinicalStatusData> clinicalStatusData = summary.getCurrentClinicalStatusData();
        document.add(createSectionHeader("Current Clinical Status"));
        document.add(createSectionDescription(
                "Overview of current condition, recent changes, treatments, and care provided. Provides the 'why' a patient summary is needed."
        ));
        if (clinicalStatusData != null && !clinicalStatusData.isEmpty()) {
            Paragraph clinicalStatusParagraph = new Paragraph();
            for (CurrentClinicalStatusData data : clinicalStatusData) {
                clinicalStatusParagraph.add(safeValue(data.getNote()) + "\n");
            }

            document.add(clinicalStatusParagraph);
        } else {
            document.add(new Paragraph("No values"));
        }
    }

    private String safeValue(Object value) {
        return value != null ? value.toString() : "";
    }

    /**
     * Compare two MedicationStatementData objects by startDate, descending.
     * Null dates are pushed to the bottom.
     */
    private int compareByStartDateDesc(MedicationStatementData m1, MedicationStatementData m2) {
        if (m1.getStartDate() == null && m2.getStartDate() == null) return 0;
        if (m1.getStartDate() == null) return 1;
        if (m2.getStartDate() == null) return -1;
        return m2.getStartDate().compareTo(m1.getStartDate());
    }

    /**
     * Create the medication table with the 9-column header row.
     */
    private Table createMedicationTableWithHeader(boolean greyOut) {
        Table medicationTable = createTable(9);

        Cell cell;

        cell = createCell("Medication", true);
        if (greyOut) {
            cell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        medicationTable.addCell(cell);

        cell = createCell("Dose", true);
        if (greyOut) {
            cell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        medicationTable.addCell(cell);

        cell = createCell("Unit", true);
        if (greyOut) {
            cell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        medicationTable.addCell(cell);

        cell = createCell("Route", true);
        if (greyOut) {
            cell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        medicationTable.addCell(cell);

        cell = createCell("Frequency", true);
        if (greyOut) {
            cell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        medicationTable.addCell(cell);

        cell = createCell("PRN?", true);
        if (greyOut) {
            cell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        medicationTable.addCell(cell);

        cell = createCell("Indication", true);
        if (greyOut) {
            cell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        medicationTable.addCell(cell);

        cell = createCell("Start Date", true);
        if (greyOut) {
            cell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        medicationTable.addCell(cell);

        cell = createCell("End Date", true);
        if (greyOut) {
            cell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        medicationTable.addCell(cell);

        return medicationTable;
    }

    /**
     * Add a single medication row to the table.
     */
    private void addMedicationRow(Table table, MedicationStatementData med, boolean greyOut) {
        Cell cell;

        cell = createCell(safeValue(med.getMedication()), false);
        if (greyOut) {
            cell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        table.addCell(cell);

        cell = createCell(safeValue(med.getDose()), false);
        if (greyOut) {
            cell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        table.addCell(cell);

        cell = createCell(safeValue(med.getUnit()), false);
        if (greyOut) {
            cell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        table.addCell(cell);

        cell = createCell(safeValue(med.getRoute()), false);
        if (greyOut) {
            cell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        table.addCell(cell);

        cell = createCell(safeValue(med.getFrequency()), false);
        if (greyOut) {
            cell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        table.addCell(cell);

        cell = createCell(med.isPrn() ? "Yes" : "", false);
        if (greyOut) {
            cell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        table.addCell(cell);

        cell = createCell(safeValue(med.getIndication()), false);
        if (greyOut) {
            cell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        table.addCell(cell);

        cell = createCell(med.getStartDate() != null ? med.getStartDate().toString() : "", false);
        if (greyOut) {
            cell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        table.addCell(cell);

        cell = createCell(med.getEndDate() != null ? med.getEndDate().toString() : "", false);
        if (greyOut) {
            cell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        table.addCell(cell);
    }

    /**
     * Add a "Notes" row spanning all columns, matching the original style.
     */
    private void addMedicationNotesRow(Table table, String note, boolean greyOut) {
        // Header cell for "Notes"
        Cell headerCell = createEmptyCell(1, 9, true).add(new Paragraph("Notes"));
        if (greyOut) {
            headerCell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        table.addCell(headerCell);

        // Content cell for the actual notes
        Cell noteCell = createEmptyCell(1, 9, false)
                .add(safeParagraph(note))
                .setBackgroundColor(PdfGeneratorHelper.LIGHT_GRAY_COLOR);
        if (greyOut) {
            noteCell.setFontColor(PdfGeneratorHelper.GRAY_COLOR);
        }
        table.addCell(noteCell);
    }

}
