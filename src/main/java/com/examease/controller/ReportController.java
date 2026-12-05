package com.examease.controller;

import com.examease.model.SeatAssignment;
import com.examease.service.ReportService;
import com.examease.service.ReportService.HallChart;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/reports")
public class ReportController {
    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/seating")
    public List<HallChart> seating(
            @RequestParam LocalDate date, @RequestParam String session) {
        return reportService.seatingChart(date, session);
    }

    @GetMapping("/attendance")
    public List<SeatAssignment> attendance(
            @RequestParam LocalDate date,
            @RequestParam String session,
            @RequestParam(required = false) String hallId) {
        return reportService.attendanceSheet(date, session, hallId);
    }

    @GetMapping(value = "/seating.csv", produces = "text/csv")
    public ResponseEntity<String> seatingCsv(
            @RequestParam LocalDate date, @RequestParam String session) {
        return csvResponse("seating-chart.csv", reportService.seatingCsv(date, session));
    }

    @GetMapping(value = "/attendance.csv", produces = "text/csv")
    public ResponseEntity<String> attendanceCsv(
            @RequestParam LocalDate date,
            @RequestParam String session,
            @RequestParam(required = false) String hallId) {
        return csvResponse("attendance-sheet.csv",
                reportService.attendanceCsv(date, session, hallId));
    }

    private ResponseEntity<String> csvResponse(String filename, String contents) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv; charset=utf-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + filename + "\"")
                .body(contents);
    }
}
