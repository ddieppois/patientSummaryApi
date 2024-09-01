package com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGenerator;

import com.itextpdf.io.source.ByteArrayOutputStream;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import static com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGenerator.utils.PdfGeneratorHelper.*;

@Service
@Slf4j
public class PatientSummaryPdfGeneratorService {

    public byte[] generatePatientSummaryPdf(PatientSummaryResponse summary) {
        log.info("Generating PDF for Patient ID: {}", summary.getPatientId());
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PdfWriter writer = new PdfWriter(baos);
        PdfDocument pdf = new PdfDocument(writer);
        Document document = new Document(pdf);

        // Patient Demographic Data
        PatientDemographicData demographicData = summary.getPatientDemographicData();

        // Add content to the PDF
        String patientNameTitle = "Patient Summary for " + demographicData.getLastName() + " " + demographicData.getFirstName() + " #" + summary.getPatientId();
        document.add(createMainSectionHeader(patientNameTitle));

        // Add an empty paragraph for spacing
        document.add(new Paragraph(" "));

        document.add(createSectionHeader("Patient Information"));
        if (demographicData != null) {
            Table demographicTable = createTable(3);

            // First row: Last Name, First Name, Name Used
            demographicTable.addCell(createCell("Last Name", true));
            demographicTable.addCell(createCell("First Name", true));
            demographicTable.addCell(createCell("Name Used", true));

            demographicTable.addCell(createCell(demographicData.getLastName(), false));
            demographicTable.addCell(createCell(demographicData.getFirstName(), false));
            demographicTable.addCell(createCell(demographicData.getNameUsed(), false));

            // Second row: Date of Birth, Gender, Gender Identity
            demographicTable.addCell(createCell("Date of Birth", true));
            demographicTable.addCell(createCell("Gender", true));
            demographicTable.addCell(createCell("Gender Identity", true));

            demographicTable.addCell(createCell(demographicData.getDob() != null ? demographicData.getDob().toString() : "", false));
            demographicTable.addCell(createCell(demographicData.getGender(), false));
            demographicTable.addCell(createCell(demographicData.getGenderIdentity(), false));

            // Third row: Personal Health Number, Cell Phone, Home Phone
            demographicTable.addCell(createCell("Personal Health Number", true));
            demographicTable.addCell(createCell("Cell Phone", true));
            demographicTable.addCell(createCell("Home Phone", true));

            demographicTable.addCell(createCell(demographicData.getHealthNumber(), false));
            demographicTable.addCell(createCell(demographicData.getCellPhone(), false));
            demographicTable.addCell(createCell(demographicData.getHomePhone(), false));

            // Fourth row: Preferred Language, Interpreter Needed, Email
            demographicTable.addCell(createCell("Preferred Language", true));
            demographicTable.addCell(createCell("Interpreter Needed?", true));
            demographicTable.addCell(createCell("Email", true));

            demographicTable.addCell(createCell(demographicData.getPreferredLanguage(), false));
            demographicTable.addCell(createCell(demographicData.isInterpreterNeeded() ? "Yes" : "No", false));
            demographicTable.addCell(createCell(demographicData.getEmail(), false));

            // Fifth row: Address header spanning the full row
            demographicTable.addCell(createEmptyCell(1, 3, true).add(new Paragraph("Address"))
                    .setTextAlignment(TextAlignment.LEFT));
            demographicTable.addCell(createEmptyCell(1, 3, false).add(safeParagraph(demographicData.getAddress())));

            // Sixth row: Family Contact, Relationship, Family Phone
            demographicTable.addCell(createCell("Family Contact", true));
            demographicTable.addCell(createCell("Relationship", true));
            demographicTable.addCell(createCell("Family Phone", true));

            demographicTable.addCell(createCell(demographicData.getFamilyContact(), false));
            demographicTable.addCell(createCell(demographicData.getRelationship(), false));
            demographicTable.addCell(createCell(demographicData.getFamilyPhone(), false));

            // Seventh row: Notes header spanning the full row
            demographicTable.addCell(createEmptyCell(1, 3, true).add(new Paragraph("Notes"))
                    .setTextAlignment(TextAlignment.LEFT));
            demographicTable.addCell(createEmptyCell(1, 3, false).add(safeParagraph(demographicData.getNotes())));

            // Adding the table to the document
            document.add(demographicTable);
        }

        document.add(new Paragraph(" "));

        // Practitioner Data
        document.add(createSectionHeader("Provider/Source Information"));
        PractitionerData practitionerData = summary.getPractitionerData();
        if (practitionerData != null) {
            // Add a section header
            document.add(createSectionHeader("Provider/Source Information"));

            Table practitionerTable = createTable(3);

            // First row: Last Name, First Name, MSP
            practitionerTable.addCell(createCell("Last Name", true));
            practitionerTable.addCell(createCell("First Name", true));
            practitionerTable.addCell(createCell("MSP", true));

            practitionerTable.addCell(createCell(practitionerData.getLastName(), false));
            practitionerTable.addCell(createCell(practitionerData.getFirstName(), false));
            practitionerTable.addCell(createCell(practitionerData.getMsp(), false));

            // Second row: Qualification, Phone, Alternate Phone
            practitionerTable.addCell(createCell("Qualification", true));
            practitionerTable.addCell(createCell("Phone", true));
            practitionerTable.addCell(createCell("Alternate Phone", true));

            practitionerTable.addCell(createCell(practitionerData.getQualification(), false));
            practitionerTable.addCell(createCell(practitionerData.getPhone(), false));
            practitionerTable.addCell(createCell(practitionerData.getAlternatePhone(), false));

            // Third row: Most Responsible Provider (MRP)
            if (!practitionerData.isPrimaryCareProvider()) {
                practitionerTable.addCell(createEmptyCell(1, 2, true).add(new Paragraph("Most Responsible Provider (MRP)"))
                        .setTextAlignment(TextAlignment.LEFT));
                practitionerTable.addCell(createCell("No", false));

                practitionerTable.addCell(createCell("MRP Name", true));
                practitionerTable.addCell(createEmptyCell(1, 2, false).add(safeParagraph(practitionerData.getMrpName())));
            } else {
                practitionerTable.addCell(createEmptyCell(1, 2, true).add(new Paragraph("Most Responsible Provider (MRP)"))
                        .setTextAlignment(TextAlignment.LEFT));
                practitionerTable.addCell(createCell("Yes", false));
            }

            // Fourth row: Address (spanning two cells), Fax
            practitionerTable.addCell(createEmptyCell(1, 2, true).add(new Paragraph("Address"))
                    .setTextAlignment(TextAlignment.LEFT));
            practitionerTable.addCell(createCell("Fax", true));

            practitionerTable.addCell(createEmptyCell(1, 2, false).add(safeParagraph(practitionerData.getAddress())));
            practitionerTable.addCell(safeParagraph(practitionerData.getFax()));

            // Adding the table to the document
            document.add(practitionerTable);
        }

        // Problems
        if (summary.getProblemData() != null && !summary.getProblemData().isEmpty()) {
            // Add section header
            document.add(createSectionHeader("Problems"));

            // Add section description
            document.add(createSectionDescription(
                    "List of clinical conditions, problems, diagnoses, or other events, situations, issues, or clinical concepts that have/had risen to a level of concern. Can include the name of other clinicians (e.g., specialists) involved in addressing the problem in the free text section."
            ));

            // Create a table for the problems
            Table problemTable = createTable(3);

            // First row: Problem, Onset Date, Active (only added once as a header)
            problemTable.addCell(createCell("Problem", true));
            problemTable.addCell(createCell("Onset Date", true));
            problemTable.addCell(createCell("Active", true));

            // Loop through each problem
            for (ProblemData problem : summary.getProblemData()) {
                // Problem data
                problemTable.addCell(createCell(problem.getProblem(), false));
                problemTable.addCell(createCell(problem.getOnsetDate() != null ? problem.getOnsetDate().toString() : "", false));
                problemTable.addCell(createCell(problem.isActive() ? "Yes" : "No", false));

                // Notes row, spanning 3 columns
                problemTable.addCell(createEmptyCell(1, 1, true).add(new Paragraph("Note")));
                problemTable.addCell(createEmptyCell(1, 2, false).add(safeParagraph(problem.getNote())));
            }

            // Add the problem table to the document
            document.add(problemTable);
        }

        // Allergies & Intolerances
        if (summary.getAllergiesIntoleranceData() != null && !summary.getAllergiesIntoleranceData().isEmpty()) {
            document.add(new Paragraph("Allergies & Intolerances:"));
            for (AllergiesIntoleranceData allergy : summary.getAllergiesIntoleranceData()) {
                document.add(new Paragraph(" - Allergen: " + allergy.getAllergen()));
                document.add(new Paragraph("   Reaction: " + allergy.getReaction()));
                document.add(new Paragraph("   Date Identified: " + allergy.getDateIdentified()));
            }
        }

        // Procedures
        if (summary.getProcedureData() != null && !summary.getProcedureData().isEmpty()) {
            document.add(new Paragraph("Procedures:"));
            for (ProcedureData procedure : summary.getProcedureData()) {
                document.add(new Paragraph(" - Procedure: " + procedure.getProcedure()));
                document.add(new Paragraph("   Date Performed: " + procedure.getDatePerformed()));
                document.add(new Paragraph("   Notes: " + procedure.getNote()));
            }
        }

        // Immunizations
        if (summary.getImmunizationData() != null && !summary.getImmunizationData().isEmpty()) {
            document.add(new Paragraph("Immunizations:"));
            for (ImmunizationData immunization : summary.getImmunizationData()) {
                document.add(new Paragraph(" - Agent: " + immunization.getAgent()));
                document.add(new Paragraph("   Date Administered: " + immunization.getDateAdministered()));
            }
        }

        // Medications
        MedicationData medicationData = summary.getMedicationData();
        if (medicationData != null && medicationData.getMedicationStatementList() != null && !medicationData.getMedicationStatementList().isEmpty()) {
            document.add(new Paragraph("Medications:"));
            for (MedicationStatementData medication : medicationData.getMedicationStatementList()) {
                document.add(new Paragraph(" - Medication: " + medication.getMedication()));
                document.add(new Paragraph("   Dose: " + medication.getDose() + " " + medication.getUnit()));
                document.add(new Paragraph("   Frequency: " + medication.getFrequency()));
                document.add(new Paragraph("   PRN: " + (medication.isPrn() ? "Yes" : "No")));
                document.add(new Paragraph("   Indication: " + medication.getIndication()));
                document.add(new Paragraph("   Start Date: " + medication.getStartDate()));
                document.add(new Paragraph("   End Date: " + medication.getEndDate()));
            }
            document.add(new Paragraph("Notes: " + medicationData.getNote()));
        }

        // Close the document
        document.close();
        return baos.toByteArray();
    }
}
