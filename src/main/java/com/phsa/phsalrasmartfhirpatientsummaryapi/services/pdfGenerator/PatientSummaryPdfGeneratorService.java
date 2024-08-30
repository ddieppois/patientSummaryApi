package com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGenerator;

import com.itextpdf.io.source.ByteArrayOutputStream;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.PatientSummaryResponse;
import com.phsa.phsalrasmartfhirpatientsummaryapi.models.emrModels.*;
import com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGenerator.utils.PdfGeneratorHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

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
        document.add(PdfGeneratorHelper.createMainSectionHeader(patientNameTitle));

        // Add an empty paragraph for spacing
        document.add(new Paragraph(" "));

        document.add(PdfGeneratorHelper.createSectionHeader("Patient Information"));
        if (demographicData != null) {
            Table demographicTable = PdfGeneratorHelper.createTable(3);

            // First row: Last Name, First Name, Name Used
            demographicTable.addCell(PdfGeneratorHelper.createCell("Last Name", true));
            demographicTable.addCell(PdfGeneratorHelper.createCell("First Name", true));
            demographicTable.addCell(PdfGeneratorHelper.createCell("Name Used", true));

            demographicTable.addCell(PdfGeneratorHelper.createCell(demographicData.getLastName(), false));
            demographicTable.addCell(PdfGeneratorHelper.createCell(demographicData.getFirstName(), false));
            demographicTable.addCell(PdfGeneratorHelper.createCell(demographicData.getNameUsed(), false));

            // Second row: Date of Birth, Gender, Gender Identity
            demographicTable.addCell(PdfGeneratorHelper.createCell("Date of Birth", true));
            demographicTable.addCell(PdfGeneratorHelper.createCell("Gender", true));
            demographicTable.addCell(PdfGeneratorHelper.createCell("Gender Identity", true));

            demographicTable.addCell(PdfGeneratorHelper.createCell(demographicData.getDob() != null ? demographicData.getDob().toString() : "", false));
            demographicTable.addCell(PdfGeneratorHelper.createCell(demographicData.getGender(), false));
            demographicTable.addCell(PdfGeneratorHelper.createCell(demographicData.getGenderIdentity(), false));

            // Third row: Personal Health Number, Cell Phone, Home Phone
            demographicTable.addCell(PdfGeneratorHelper.createCell("Personal Health Number", true));
            demographicTable.addCell(PdfGeneratorHelper.createCell("Cell Phone", true));
            demographicTable.addCell(PdfGeneratorHelper.createCell("Home Phone", true));

            demographicTable.addCell(PdfGeneratorHelper.createCell(demographicData.getHealthNumber(), false));
            demographicTable.addCell(PdfGeneratorHelper.createCell(demographicData.getCellPhone(), false));
            demographicTable.addCell(PdfGeneratorHelper.createCell(demographicData.getHomePhone(), false));

            // Fourth row: Preferred Language, Interpreter Needed, Email
            demographicTable.addCell(PdfGeneratorHelper.createCell("Preferred Language", true));
            demographicTable.addCell(PdfGeneratorHelper.createCell("Interpreter Needed?", true));
            demographicTable.addCell(PdfGeneratorHelper.createCell("Email", true));

            demographicTable.addCell(PdfGeneratorHelper.createCell(demographicData.getPreferredLanguage(), false));
            demographicTable.addCell(PdfGeneratorHelper.createCell(demographicData.isInterpreterNeeded() ? "Yes" : "No", false));
            demographicTable.addCell(PdfGeneratorHelper.createCell(demographicData.getEmail(), false));

            // Fifth row: Address header spanning the full row
            demographicTable.addCell(new Cell(1, 3).add(PdfGeneratorHelper.createCell("Address", true))
                    .setTextAlignment(TextAlignment.LEFT));
            demographicTable.addCell(new Cell(1, 3).add(new Paragraph(demographicData.getAddress())));

            // Sixth row: Family Contact, Relationship, Family Phone
            demographicTable.addCell(PdfGeneratorHelper.createCell("Family Contact", true));
            demographicTable.addCell(PdfGeneratorHelper.createCell("Relationship", true));
            demographicTable.addCell(PdfGeneratorHelper.createCell("Family Phone", true));

            demographicTable.addCell(PdfGeneratorHelper.createCell(demographicData.getFamilyContact(), false));
            demographicTable.addCell(PdfGeneratorHelper.createCell(demographicData.getRelationship(), false));
            demographicTable.addCell(PdfGeneratorHelper.createCell(demographicData.getFamilyPhone(), false));

            // Seventh row: Notes header spanning the full row
            demographicTable.addCell(new Cell(1, 3).add(PdfGeneratorHelper.createCell("Notes", true))
                    .setTextAlignment(TextAlignment.LEFT));
            demographicTable.addCell(new Cell(1, 3).add(new Paragraph(demographicData.getNotes())));

            // Adding the table to the document
            document.add(demographicTable);
        }

        // Practitioner Data
        PractitionerData practitionerData = summary.getPractitionerData();
        if (practitionerData != null) {
            document.add(new Paragraph("Practitioner Name: " + practitionerData.getFirstName() + " " + practitionerData.getLastName()));
            document.add(new Paragraph("MSP: " + practitionerData.getMsp()));
            document.add(new Paragraph("Qualification: " + practitionerData.getQualification()));
            document.add(new Paragraph("Phone: " + practitionerData.getPhone()));
            document.add(new Paragraph("Primary Care Provider: " + (practitionerData.isPrimaryCareProvider() ? "Yes" : "No")));
            document.add(new Paragraph("Address: " + practitionerData.getAddress()));
            document.add(new Paragraph("Fax: " + practitionerData.getFax()));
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

        // Problems
        if (summary.getProblemData() != null && !summary.getProblemData().isEmpty()) {
            document.add(new Paragraph("Problems:"));
            for (ProblemData problem : summary.getProblemData()) {
                document.add(new Paragraph(" - Problem: " + problem.getProblem()));
                document.add(new Paragraph("   Onset Date: " + problem.getOnsetDate()));
                document.add(new Paragraph("   Active: " + (problem.isActive() ? "Yes" : "No")));
                document.add(new Paragraph("   Notes: " + problem.getNote()));
            }
        }

        // Close the document
        document.close();
        return baos.toByteArray();
    }
}
