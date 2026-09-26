package com.efforttracker.api.reports;

import com.efforttracker.api.reports.dto.ReportEntryRow;
import com.efforttracker.api.reports.dto.ReportResponse;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Service
public class ExportService {

    public byte[] toExcel(ReportResponse summary, java.util.List<ReportEntryRow> rows) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle headerStyle = headerStyle(workbook);

            writeSummarySheet(workbook, headerStyle, summary);
            writeEntriesSheet(workbook, headerStyle, rows);

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to build Excel export", e);
        }
    }

    public byte[] toPdf(ReportResponse summary, java.util.List<ReportEntryRow> rows) {
        Document document = new Document(PageSize.A4.rotate());
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 16, Font.BOLD);
            Font headingFont = new Font(Font.HELVETICA, 12, Font.BOLD);

            document.add(new Paragraph("Effort Tracking Report", titleFont));
            document.add(new Paragraph("Period: " + summary.from() + " to " + summary.to()));
            document.add(new Paragraph("Total hours: " + summary.totalHours()));
            document.add(blankLine());

            document.add(new Paragraph("By person", headingFont));
            document.add(twoColumnTable(
                    "Person", "Hours",
                    summary.byPerson().stream().map(p -> new String[] {p.fullName(), p.totalHours().toString()}).toList()));
            document.add(blankLine());

            document.add(new Paragraph("By project", headingFont));
            document.add(twoColumnTable(
                    "Project", "Hours",
                    summary.byProject().stream()
                            .map(p -> new String[] {p.projectName(), p.totalHours().toString()}).toList()));
            document.add(blankLine());

            document.add(new Paragraph("By week", headingFont));
            document.add(twoColumnTable(
                    "Week starting", "Hours",
                    summary.byWeek().stream()
                            .map(w -> new String[] {w.weekStart().toString(), w.totalHours().toString()}).toList()));
            document.add(blankLine());

            document.add(new Paragraph("Entries", headingFont));
            document.add(entriesTable(rows));

            document.close();
            return out.toByteArray();
        } catch (DocumentException | IOException e) {
            throw new IllegalStateException("Failed to build PDF export", e);
        }
    }

    private Paragraph blankLine() {
        return new Paragraph(" ");
    }

    private PdfPTable twoColumnTable(String header1, String header2, java.util.List<String[]> rows) {
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(60);
        table.setHorizontalAlignment(Element.ALIGN_LEFT);
        addHeaderCell(table, header1);
        addHeaderCell(table, header2);
        for (String[] row : rows) {
            table.addCell(row[0]);
            table.addCell(row[1]);
        }
        return table;
    }

    private PdfPTable entriesTable(java.util.List<ReportEntryRow> rows) {
        PdfPTable table = new PdfPTable(7);
        table.setWidthPercentage(100);
        for (String header : new String[] {"Date", "Person", "Project", "Task", "Hours", "Description", "State"}) {
            addHeaderCell(table, header);
        }
        for (ReportEntryRow row : rows) {
            table.addCell(row.entryDate().toString());
            table.addCell(row.personFullName());
            table.addCell(row.projectName());
            table.addCell(row.taskName());
            table.addCell(row.hours().toString());
            table.addCell(row.description());
            table.addCell(row.workState().name());
        }
        return table;
    }

    private void addHeaderCell(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new com.lowagie.text.Phrase(text, new Font(Font.HELVETICA, 10, Font.BOLD)));
        table.addCell(cell);
    }

    private CellStyle headerStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        org.apache.poi.ss.usermodel.Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        return style;
    }

    private void writeSummarySheet(Workbook workbook, CellStyle headerStyle, ReportResponse summary) {
        Sheet sheet = workbook.createSheet("Summary");
        int r = 0;
        r = writeRow(sheet, r, "Period", summary.from() + " to " + summary.to());
        r = writeRow(sheet, r, "Total hours", summary.totalHours().toString());
        r++;

        r = writeHeaderRow(sheet, headerStyle, r, "By person", "Hours");
        for (ReportResponse.PersonTotal p : summary.byPerson()) {
            r = writeRow(sheet, r, p.fullName(), p.totalHours().toString());
        }
        r++;

        r = writeHeaderRow(sheet, headerStyle, r, "By project", "Hours");
        for (ReportResponse.ProjectTotal p : summary.byProject()) {
            r = writeRow(sheet, r, p.projectName(), p.totalHours().toString());
        }
        r++;

        r = writeHeaderRow(sheet, headerStyle, r, "By week starting", "Hours");
        for (ReportResponse.WeekTotal w : summary.byWeek()) {
            writeRow(sheet, r, w.weekStart().toString(), w.totalHours().toString());
            r++;
        }

        for (int c = 0; c < 2; c++) {
            sheet.autoSizeColumn(c);
        }
    }

    private void writeEntriesSheet(Workbook workbook, CellStyle headerStyle, java.util.List<ReportEntryRow> rows) {
        Sheet sheet = workbook.createSheet("Entries");
        Row header = sheet.createRow(0);
        String[] headers = {"Date", "Person", "Project", "Task", "Hours", "Description", "State"};
        for (int c = 0; c < headers.length; c++) {
            Cell cell = header.createCell(c);
            cell.setCellValue(headers[c]);
            cell.setCellStyle(headerStyle);
        }

        int r = 1;
        for (ReportEntryRow row : rows) {
            Row excelRow = sheet.createRow(r++);
            excelRow.createCell(0).setCellValue(row.entryDate().toString());
            excelRow.createCell(1).setCellValue(row.personFullName());
            excelRow.createCell(2).setCellValue(row.projectName());
            excelRow.createCell(3).setCellValue(row.taskName());
            excelRow.createCell(4).setCellValue(row.hours().doubleValue());
            excelRow.createCell(5).setCellValue(row.description());
            excelRow.createCell(6).setCellValue(row.workState().name());
        }

        for (int c = 0; c < headers.length; c++) {
            sheet.autoSizeColumn(c);
        }
    }

    private int writeHeaderRow(Sheet sheet, CellStyle headerStyle, int rowIndex, String label1, String label2) {
        Row row = sheet.createRow(rowIndex);
        Cell c0 = row.createCell(0);
        c0.setCellValue(label1);
        c0.setCellStyle(headerStyle);
        Cell c1 = row.createCell(1);
        c1.setCellValue(label2);
        c1.setCellStyle(headerStyle);
        return rowIndex + 1;
    }

    private int writeRow(Sheet sheet, int rowIndex, String label, String value) {
        Row row = sheet.createRow(rowIndex);
        row.createCell(0).setCellValue(label);
        row.createCell(1).setCellValue(value);
        return rowIndex + 1;
    }
}
