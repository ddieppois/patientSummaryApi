package com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGeneratorServices.utils;

import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.colors.Color;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class PdfGeneratorHelper {

    public static final Color GRAY_COLOR = new DeviceRgb(128, 128, 128);
    public static final Color WHITE_COLOR = new DeviceRgb(255, 255, 255);
    public static final Color LIGHT_GRAY_COLOR = new DeviceRgb(240, 240, 240);

    public static Cell createCell(String content, boolean isHeader) {
        if (content == null) {
            content = "";
        }

        Cell cell = new Cell().add(new Paragraph(content).setFontSize(11));
        cell.setPadding(5);

        if (isHeader) {
            cell.setPadding(3);
            cell.setHeight(19);
            cell.setTextAlignment(TextAlignment.CENTER);
        } else {
            cell.setTextAlignment(TextAlignment.LEFT);
        }

        return cell;
    }

    public static Cell createEmptyCell(int rowspan, int colspan, boolean isHeader) {
        Cell cell = new Cell(rowspan, colspan);
        cell.setPadding(5);

        if (isHeader) {
            cell.setTextAlignment(TextAlignment.CENTER);
        } else {
            cell.setTextAlignment(TextAlignment.LEFT);
        }

        return cell;
    }

    // Create a paragraph safely, handling null content
    public static Paragraph safeParagraph(String content) {
        return new Paragraph(content != null ? content : "");
    }

    // Create a table with a specific number of columns
    public static Table createTable(int numColumns) {
        Table table = new Table(UnitValue.createPercentArray(numColumns)).useAllAvailableWidth();
        table.setMarginBottom(10);
        table.setBorder(Border.NO_BORDER);
        return table;
    }

    // Create a main section header with a dark blue background
    public static Table createMainSectionHeader() {
        try {
            PdfFont italicFont = PdfFontFactory.createFont(StandardFonts.HELVETICA_OBLIQUE);
            // Get the current date in the desired format (e.g., "January 1, 2025")
            String currentDate = LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM d, yyyy"));

            // Create a table with two columns: title and logo
            Table headerTable = new Table(UnitValue.createPercentArray(new float[]{85, 15})).useAllAvailableWidth();

            // Title Cell
            Cell titleCell = new Cell()
                    .add(new Paragraph("Patient Summary"))
                    .setTextAlignment(TextAlignment.CENTER)
                    .setBorder(Border.NO_BORDER);
            Cell dateCell = new Cell()
                    .add(new Paragraph(currentDate).setFont(italicFont))
                    .setTextAlignment(TextAlignment.RIGHT)
                    .setFontSize(7)
                    .setBorder(Border.NO_BORDER);
            headerTable.addCell(titleCell);
            headerTable.addCell(dateCell);
            headerTable.setBorder(Border.NO_BORDER);
            return headerTable;
        } catch (Exception e) {
            throw new RuntimeException("Error creating main section header", e);
        }
    }

    // Create a subsection header with a lighter blue background
    public static Paragraph createSectionHeader(String title) {
        if (title == null) {
            title = "";
        }
        return new Paragraph(title)
                .setFontSize(14)
                .setBold()
                .setTextAlignment(TextAlignment.LEFT)
                .setPaddingTop(5);
//                .setPaddingBottom(5);
    }

    public static Paragraph createSubSectionHeader(String title) {
        if (title == null) {
            title = "";
        }
        return new Paragraph(title)
                .setFontSize(12)
                .setBold()
                .setTextAlignment(TextAlignment.CENTER)
                .setPaddingTop(5)
                .setPaddingBottom(5);
    }

    // Add a description or note under section header
    public static Paragraph createSectionDescription(String description) {
        PdfFont italicFont = null;
        try {
            italicFont = PdfFontFactory.createFont(StandardFonts.HELVETICA_OBLIQUE);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return new Paragraph(description)
                .setFont(italicFont)
                .setFontSize(10)
//                .setPadding(5)
                .setBorder(Border.NO_BORDER)
                .setTextAlignment(TextAlignment.LEFT);
    }

    public static Text createBoldText(String text) {
        try {
            PdfFont boldFont = PdfFontFactory.createFont(com.itextpdf.io.font.constants.StandardFonts.HELVETICA_BOLD);
            return new Text(text).setFont(boldFont).setFontSize(10); // Adjust font size as needed
        } catch (Exception e) {
            throw new RuntimeException("Error creating bold text", e);
        }
    }

    public static String safeValue(Object value) {
        return value != null ? value.toString() : "";
    }
}
