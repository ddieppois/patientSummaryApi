package com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGeneratorServices;

import com.itextpdf.io.source.ByteArrayOutputStream;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.*;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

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

        generatePatientSection(summary, document);
        generatePractitionerSection(summary, document);
        generateProblemsSection(summary, document);
        generateProcedureSection(summary, document);
        generateMedicationSection(summary, document);
        generateAllergiesIntolerancesSection(summary, document);
        generateImmunizationSection(summary, document);

        document.close();
        return byteArrayOutputStream.toByteArray();
    }

    private void generateImmunizationSection(PatientSummaryResponse summary, Document document) {
        List<ImmunizationData> immunizations = summary.getImmunizationData();
        if (immunizations != null && !immunizations.isEmpty()) {
            document.add(createSectionHeader("Immunizations"));

            Table immunizationTable = createTable(2);

            immunizationTable.addCell(createCell("Vaccine", true));
            immunizationTable.addCell(createCell("Date Administered", true));

            for (ImmunizationData immunization : immunizations) {
                immunizationTable.addCell(createCell(immunization.getAgent(), false));
                immunizationTable.addCell(createCell(immunization.getDateAdministered() != null ? immunization.getDateAdministered().toString() : "N/A", false));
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
        // Medications
        MedicationData medicationData = summary.getMedicationData();
        if (medicationData != null && medicationData.getMedicationStatementList() != null && !medicationData.getMedicationStatementList().isEmpty()) {
            document.add(createSectionHeader("Medications"));

            Table medicationTable = createTable(6);

            medicationTable.addCell(createCell("Medication", true));
            medicationTable.addCell(createCell("Dose", true));
            medicationTable.addCell(createCell("Frequency", true));
            medicationTable.addCell(createCell("PRN?", true));
            medicationTable.addCell(createCell("Start Date", true));
            medicationTable.addCell(createCell("End Date", true));

            for (MedicationStatementData medication : medicationData.getMedicationStatementList()) {
                medicationTable.addCell(createCell(medication.getMedication(), false));
                medicationTable.addCell(createCell(String.valueOf(medication.getDose()), false));
                medicationTable.addCell(createCell(medication.getFrequency(), false));
                medicationTable.addCell(createCell(medication.isPrn() ? "Yes" : "", false));
                medicationTable.addCell(createCell(medication.getStartDate() != null ? medication.getStartDate().toString() : "", false));
                medicationTable.addCell(createCell(medication.getEndDate() != null ? medication.getEndDate().toString() : "", false));
            }

            medicationTable.addCell(createEmptyCell(1, 6, true).add(new Paragraph("Notes")));
            medicationTable.addCell(createEmptyCell(1, 6, false).add(safeParagraph(medicationData.getNote())).setBackgroundColor(LIGHT_YELLOW_COLOR));

            document.add(medicationTable);
        }
    }

    private void generateProcedureSection(PatientSummaryResponse summary, Document document) {
        // Procedures
        if (summary.getProcedureData() != null && !summary.getProcedureData().isEmpty()) {
            document.add(createSectionHeader("Procedures"));

            document.add(createSectionDescription(
                    "A description of the patient's past procedures pertinent to the summary. Can include the name of the specialist who performed the procedure in the free text section."
            ));

            Table procedureTable = createTable(3);

            procedureTable.addCell(createEmptyCell(1, 2, true).add(new Paragraph("Procedure and notes"))
            );
            procedureTable.addCell(createCell("Date Performed", true));

            for (ProcedureData procedure : summary.getProcedureData()) {
                procedureTable.addCell(createEmptyCell(1, 2, false).add(safeParagraph(procedure.getProcedure())));
                procedureTable.addCell(createCell(procedure.getDatePerformed() != null ? procedure.getDatePerformed().toString() : "", false));

                procedureTable.addCell(createEmptyCell(1, 3, false).add(safeParagraph(procedure.getNote())).setBackgroundColor(LIGHT_YELLOW_COLOR));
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

            // Active Problems Section
            if (!activeProblems.isEmpty()) {
                document.add(createSubSectionHeader("Active Problems", LIGHT_BLUE_COLOR));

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

                document.add(activeProblemsTable);
            }

            // Inactive Problems Section
            if (!inactiveProblems.isEmpty()) {
                document.add(createSubSectionHeader("Inactive Problems", LIGHT_BLUE_COLOR));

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

                document.add(inactiveProblemsTable);
            }
        }
    }

    private void generatePractitionerSection(PatientSummaryResponse summary, Document document) {
        // Practitioner Data
        PractitionerData practitionerData = summary.getPractitionerData();
        if (practitionerData != null) {
            document.add(createSectionHeader("Provider/Source Information"));

            Table practitionerTable = createTable(3);

            practitionerTable.addCell(createCell("Last Name", true));
            practitionerTable.addCell(createCell("First Name", true));
            practitionerTable.addCell(createCell("MSP", true));

            practitionerTable.addCell(createCell(practitionerData.getLastName(), false));
            practitionerTable.addCell(createCell(practitionerData.getFirstName(), false));
            practitionerTable.addCell(createCell(practitionerData.getMsp(), false));

            practitionerTable.addCell(createCell("Qualification", true));
            practitionerTable.addCell(createCell("Phone", true));
            practitionerTable.addCell(createCell("Alternate Phone", true));

            practitionerTable.addCell(createCell(practitionerData.getQualification() != null ? practitionerData.getQualification().getDisplay() : "", false));
            practitionerTable.addCell(createCell(practitionerData.getPhone(), false));
            practitionerTable.addCell(createCell(practitionerData.getAlternatePhone(), false));

            if (!practitionerData.isPrimaryCareProvider()) {
                practitionerTable.addCell(createEmptyCell(1, 2, true).add(new Paragraph("Most responsible provider name")));
                practitionerTable.addCell(createCell(practitionerData.getMrpName(), false));
            } else {
                practitionerTable.addCell(createEmptyCell(1, 2, true).add(new Paragraph("Is most responsible provider")));
                practitionerTable.addCell(createCell("Yes", false));
            }

            practitionerTable.addCell(createEmptyCell(1, 2, true).add(new Paragraph("Address")));
            practitionerTable.addCell(createCell("Fax", true));

            // Combine Address Fields into a Single Line
            String combinedAddress = safeValue(practitionerData.getAddressLine())
                    + (practitionerData.getCity() != null ? ", " + safeValue(practitionerData.getCity()) : "")
                    + (practitionerData.getState() != null ? ", " + safeValue(practitionerData.getState()) : "")
                    + (practitionerData.getPostalCode() != null ? " " + safeValue(practitionerData.getPostalCode()) : "")
                    + (practitionerData.getCountry() != null ? ", " + safeValue(practitionerData.getCountry()) : "");

            practitionerTable.addCell(createEmptyCell(1, 2, false).add(safeParagraph(combinedAddress)));
            practitionerTable.addCell(safeParagraph(practitionerData.getFax()));

            document.add(practitionerTable);
        }
    }


    private void generatePatientSection(PatientSummaryResponse summary, Document document) {
        PatientDemographicData demographicData = summary.getPatientDemographicData();

        String patientNameTitle = "Patient Summary for " + demographicData.getFirstName() + " " + demographicData.getLastName() + " #" + summary.getPatientId();
        document.add(createMainSectionHeader(patientNameTitle));

        document.add(new Paragraph(" "));

        document.add(createSectionHeader("Patient Information"));
        if (demographicData != null) {
            Table demographicTable = createTable(3);

            demographicTable.addCell(createCell("Last Name", true));
            demographicTable.addCell(createCell("First Name", true));
            demographicTable.addCell(createCell("Name Used", true));

            demographicTable.addCell(createCell(demographicData.getLastName(), false));
            demographicTable.addCell(createCell(demographicData.getFirstName(), false));
            demographicTable.addCell(createCell(demographicData.getNameUsed(), false));

            demographicTable.addCell(createCell("Date of Birth", true));
            demographicTable.addCell(createCell("Gender", true));
            demographicTable.addCell(createCell("Gender Identity", true));

            demographicTable.addCell(createCell(demographicData.getDob() != null ? demographicData.getDob().toString() : "", false));
            demographicTable.addCell(createCell(demographicData.getGender(), false));
            demographicTable.addCell(createCell(demographicData.getGenderIdentity(), false));

            demographicTable.addCell(createCell("Personal Health Number", true));
            demographicTable.addCell(createCell("Cell Phone", true));
            demographicTable.addCell(createCell("Home Phone", true));

            demographicTable.addCell(createCell(demographicData.getHealthNumber(), false));
            demographicTable.addCell(createCell(demographicData.getCellPhone(), false));
            demographicTable.addCell(createCell(demographicData.getHomePhone(), false));

            demographicTable.addCell(createCell("Preferred Language", true));
            demographicTable.addCell(createCell("Interpreter Needed?", true));
            demographicTable.addCell(createCell("Email", true));

            demographicTable.addCell(createCell(demographicData.getPreferredLanguage(), false));
            demographicTable.addCell(createCell(demographicData.isInterpreterNeeded() ? "Yes" : "No", false));
            demographicTable.addCell(createCell(demographicData.getEmail(), false));

            demographicTable.addCell(createEmptyCell(1, 3, true).add(new Paragraph("Address"))
            );
            demographicTable.addCell(createEmptyCell(1, 3, false).add(safeParagraph(String.join(", ",
                    demographicData.getAddressLine(),
                    demographicData.getCity(),
                    demographicData.getState(),
                    demographicData.getPostalCode(),
                    demographicData.getCountry()))));

            demographicTable.addCell(createCell("Family Contact", true));
            demographicTable.addCell(createCell("Relationship", true));
            demographicTable.addCell(createCell("Family Phone", true));

            demographicTable.addCell(createCell(demographicData.getFamilyContact(), false));
            demographicTable.addCell(createCell(demographicData.getRelationship(), false));
            demographicTable.addCell(createCell(demographicData.getFamilyPhone(), false));

            demographicTable.addCell(createEmptyCell(1, 3, true).add(new Paragraph("Notes")));
            demographicTable.addCell(createEmptyCell(1, 3, false).add(safeParagraph(demographicData.getNotes())).setBackgroundColor(LIGHT_YELLOW_COLOR));

            document.add(demographicTable);
        }
    }

    private String safeValue(Object value) {
        return value != null ? value.toString() : "";
    }
}
