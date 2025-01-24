package com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGeneratorServices.utils;

import com.itextpdf.kernel.colors.Color;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class PdfGeneratorHelper {

    private static final Color BLUE_COLOR = new DeviceRgb(33, 150, 243);
    private static final Color DARK_BLUE_COLOR = new DeviceRgb(0, 64, 128);
    public static final Color LIGHT_BLUE_COLOR = new DeviceRgb(173, 216, 230);
    public static final Color GRAY_COLOR = new DeviceRgb(128, 128, 128);
    public static final Color WHITE_COLOR = new DeviceRgb(255, 255, 255);
    public static final Color LIGHT_GRAY_COLOR = new DeviceRgb(240, 240, 240);
    public static final Color LIGHT_YELLOW_COLOR = new DeviceRgb(255, 255, 204);

    public static Cell createCell(String content, boolean isHeader) {
        if (content == null) {
            content = "";
        }

        Cell cell = new Cell().add(new Paragraph(content));
        cell.setPadding(5);

        if (isHeader) {
            cell.setPadding(3);
            cell.setHeight(19);
            cell.setBackgroundColor(BLUE_COLOR);
            cell.setFontColor(WHITE_COLOR);
            cell.setTextAlignment(TextAlignment.CENTER);
        } else {
            cell.setBackgroundColor(WHITE_COLOR);
            cell.setTextAlignment(TextAlignment.LEFT);
        }

        return cell;
    }

    public static Cell createEmptyCell(int rowspan, int colspan, boolean isHeader) {
        Cell cell = new Cell(rowspan, colspan);
        cell.setPadding(5);

        if (isHeader) {
            cell.setBackgroundColor(BLUE_COLOR);
            cell.setFontColor(WHITE_COLOR);
            cell.setTextAlignment(TextAlignment.CENTER);
        } else {
            cell.setBackgroundColor(LIGHT_GRAY_COLOR);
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
    public static Table createMainSectionHeader(String title, String logoPath) {
        if (title == null) {
            title = "";
        }

        // Get the current date in the desired format (e.g., "January 1, 2025")
        String currentDate = LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM d, yyyy"));

        // Create a table with two columns: title and logo
        Table headerTable = new Table(UnitValue.createPercentArray(new float[]{80, 20})).useAllAvailableWidth();

        // Title Cell
        Cell titleCell = new Cell()
                .add(new Paragraph(title)
                        .setFontSize(18)
                        .setBold()
                        .setFontColor(WHITE_COLOR))
                .add(new Paragraph(currentDate)
                        .setFontSize(12)
                        .setFontColor(WHITE_COLOR))
                .setBorder(Border.NO_BORDER)
                .setBackgroundColor(DARK_BLUE_COLOR);
        headerTable.addCell(titleCell);

        // Logo Cell
        try {
            Image logo = new Image(com.itextpdf.io.image.ImageDataFactory.create(logoPath))
                    .setAutoScale(true); // Automatically scale the logo
            Cell logoCell = new Cell()
                    .add(logo)
                    .setBorder(Border.NO_BORDER)
                    .setBackgroundColor(DARK_BLUE_COLOR)
                    .setTextAlignment(TextAlignment.RIGHT);
            headerTable.addCell(logoCell);
        } catch (Exception e) {
            // Handle cases where the logo cannot be loaded
            headerTable.addCell(new Cell().add(new Paragraph("")).setBorder(Border.NO_BORDER).setBackgroundColor(DARK_BLUE_COLOR));
        }

        return headerTable;
    }

    // Create a subsection header with a lighter blue background
    public static Paragraph createSectionHeader(String title) {
        if (title == null) {
            title = "";
        }
        return new Paragraph(title)
                .setFontSize(14)
                .setBold()
                .setFontColor(WHITE_COLOR)
                .setBackgroundColor(BLUE_COLOR)
                .setTextAlignment(TextAlignment.CENTER)
                .setPaddingTop(5)
                .setPaddingBottom(5);
    }

    public static Paragraph createSubSectionHeader(String title, Color backgroundColor) {
        if (title == null) {
            title = "";
        }
        return new Paragraph(title)
                .setFontSize(12)
                .setBold()
                .setFontColor(WHITE_COLOR)
                .setBackgroundColor(backgroundColor)
                .setTextAlignment(TextAlignment.CENTER)
                .setPaddingTop(5)
                .setPaddingBottom(5);
    }

    // Add a description or note under section header
    public static Paragraph createSectionDescription(String description) {
        return new Paragraph(description)
                .setFontSize(10)
                .setBackgroundColor(LIGHT_GRAY_COLOR)
                .setPadding(5)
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
