package com.efforttracker.api.reports;

import com.efforttracker.api.security.AuthenticatedPerson;
import com.efforttracker.api.timesheets.WeekState;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

// Same filters and authorization as ReportController - an export can never
// show data the on-screen report couldn't.
@RestController
public class ExportController {

    private static final MediaType XLSX_MEDIA_TYPE =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ReportService reportService;
    private final ExportService exportService;

    public ExportController(ReportService reportService, ExportService exportService) {
        this.reportService = reportService;
        this.exportService = exportService;
    }

    @GetMapping("/api/reports.xlsx")
    public ResponseEntity<byte[]> exportExcel(
            @AuthenticationPrincipal AuthenticatedPerson principal,
            @RequestParam(required = false) Long personId,
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) WeekState weekState,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        ReportService.ReportBundle bundle =
                reportService.generateBundle(principal.getId(), personId, teamId, projectId, weekState, from, to);
        byte[] file = exportService.toExcel(bundle.summary(), bundle.rows());

        return ResponseEntity.ok()
                .contentType(XLSX_MEDIA_TYPE)
                .header(HttpHeaders.CONTENT_DISPOSITION, attachmentName("effort-report", from, to, "xlsx"))
                .body(file);
    }

    @GetMapping("/api/reports.pdf")
    public ResponseEntity<byte[]> exportPdf(
            @AuthenticationPrincipal AuthenticatedPerson principal,
            @RequestParam(required = false) Long personId,
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) WeekState weekState,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        ReportService.ReportBundle bundle =
                reportService.generateBundle(principal.getId(), personId, teamId, projectId, weekState, from, to);
        byte[] file = exportService.toPdf(bundle.summary(), bundle.rows());

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, attachmentName("effort-report", from, to, "pdf"))
                .body(file);
    }

    private String attachmentName(String prefix, LocalDate from, LocalDate to, String extension) {
        String filename = prefix + "-" + from + "_to_" + to + "." + extension;
        return ContentDisposition.attachment().filename(filename).build().toString();
    }
}
