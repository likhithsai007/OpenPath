package com.openpath.controller;

import com.openpath.dto.analytics.AccessibilityReportResponse;
import com.openpath.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {
    private final AnalyticsService analyticsService;

    @GetMapping("/accessibility")
    public AccessibilityReportResponse accessibility(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analyticsService.accessibility(from, to);
    }

    @GetMapping(value = "/accessibility.csv", produces = "text/csv")
    public ResponseEntity<byte[]> csv(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) throws Exception {
        AccessibilityReportResponse r = analyticsService.accessibility(from, to);
        String csv = "metric,value\n" + "publishedResources," + r.publishedResources() + "\n" + "lowBandwidthResources," + r.lowBandwidthResources() + "\n" + "lowBandwidthCoveragePercent," + r.lowBandwidthCoveragePercent() + "\n" + "verifiedAccessibilityReviews," + r.verifiedAccessibilityReviews() + "\n" + "pathStarts," + r.pathStarts() + "\n" + "pathCompletions," + r.pathCompletions() + "\n" + "resourceViews," + r.resourceViews() + "\n";
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=openpath-accessibility-report.csv").contentType(MediaType.parseMediaType("text/csv")).body(csv.getBytes(StandardCharsets.UTF_8));
    }
}
