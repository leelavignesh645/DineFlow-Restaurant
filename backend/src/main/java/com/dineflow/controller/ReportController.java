package com.dineflow.controller;

import com.dineflow.dto.response.ReportTable;
import com.dineflow.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

/** GET /api/admin/reports/{sales|orders|customers|best-sellers|inventory}?format=json|xlsx|pdf */
@RestController
@RequestMapping("/api/admin/reports")
@RequiredArgsConstructor
public class ReportController {
    private final ReportService reports;

    @GetMapping("/{type}")
    public ResponseEntity<?> report(@PathVariable String type,
                                    @RequestParam(defaultValue = "daily") String period,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                    @RequestParam(defaultValue = "json") String format) {
        LocalDate end = to != null ? to : LocalDate.now();
        LocalDate start = from != null ? from : end.minusDays(29);
        ReportTable table = reports.build(type, period, start, end);

        if (format.equals("xlsx")) {
            return file(ExcelExporter.workbook(table), "report-" + type + ".xlsx",
                    MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        }
        if (format.equals("pdf")) {
            return file(PdfExporter.table(table), "report-" + type + ".pdf", MediaType.APPLICATION_PDF);
        }
        return ResponseEntity.ok(table);
    }

    private ResponseEntity<byte[]> file(byte[] bytes, String name, MediaType type) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + name + "\"")
                .contentType(type)
                .body(bytes);
    }
}
