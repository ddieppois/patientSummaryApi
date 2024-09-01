package com.phsa.phsalrasmartfhirpatientsummaryapi.services.pdfGenerator.utils;

import com.itextpdf.kernel.colors.Color;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;

public class PdfGeneratorHelper {

    private static final Color BLUE_COLOR = new DeviceRgb(33, 150, 243); // Blue color for headers
    private static final Color DARK_BLUE_COLOR = new DeviceRgb(0, 64, 128); // Dark blue color for main section headers

    private static final Color WHITE_COLOR = new DeviceRgb(255, 255, 255); // White color for text
    private static final Color LIGHT_GRAY_COLOR = new DeviceRgb(240, 240, 240); // Light gray color for backgrounds

    // Create a cell with text and custom styling
    public static Cell createCell(String content, boolean isHeader) {
        if (content == null) {
            content = "";
        }

        Cell cell = new Cell().add(new Paragraph(content));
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
    public static Paragraph createMainSectionHeader(String title) {
        if (title == null) {
            title = "";
        }
        Paragraph header = new Paragraph(title)
                .setFontSize(18)
                .setBold()
                .setFontColor(WHITE_COLOR)
                .setBackgroundColor(DARK_BLUE_COLOR)
                .setTextAlignment(TextAlignment.CENTER)
                .setPaddingTop(10)
                .setPaddingBottom(10);
        return header;
    }

    // Create a subsection header with a lighter blue background
    public static Paragraph createSectionHeader(String title) {
        if (title == null) {
            title = "";
        }
        Paragraph header = new Paragraph(title)
                .setFontSize(14)
                .setBold()
                .setFontColor(WHITE_COLOR)
                .setBackgroundColor(BLUE_COLOR)
                .setTextAlignment(TextAlignment.CENTER)
                .setPaddingTop(5)
                .setPaddingBottom(5);
        return header;
    }

    // Add a description or note under section header
    public static Paragraph createSectionDescription(String description) {
        Paragraph descriptionParagraph = new Paragraph(description)
                .setFontSize(10)
                .setBackgroundColor(LIGHT_GRAY_COLOR)
                .setPadding(5)
                .setTextAlignment(TextAlignment.LEFT);
        return descriptionParagraph;
    }
}
