package com.autocare360.controller;

import com.autocare360.dto.ApiResponse;
import com.autocare360.dto.ReportDtos.*;
import com.autocare360.security.SecurityUtils;
import com.autocare360.service.ReportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports & Analytics", description = "Real-time database aggregations for dashboards and CSV export")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/customer-dashboard")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<CustomerDashboardSummary>> customerDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getCustomerDashboard(SecurityUtils.currentUserId())));
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE_ADVISOR')")
    public ResponseEntity<ApiResponse<AdminDashboardSummary>> dashboard() {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getAdminDashboard()));
    }

    @GetMapping("/revenue")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<RevenueReport>> revenue(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getRevenueReport(from, to)));
    }

    @GetMapping("/services")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE_ADVISOR')")
    public ResponseEntity<ApiResponse<ServiceReport>> services(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getServiceReport(from, to)));
    }

    @GetMapping("/mechanics")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE_ADVISOR')")
    public ResponseEntity<ApiResponse<List<MechanicMetric>>> mechanics() {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getMechanicReport()));
    }

    @GetMapping("/inventory")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE_ADVISOR')")
    public ResponseEntity<ApiResponse<InventoryReport>> inventory() {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getInventoryReport()));
    }

    @GetMapping("/feedback")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE_ADVISOR')")
    public ResponseEntity<ApiResponse<FeedbackReport>> feedback() {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getFeedbackReport()));
    }

    @GetMapping("/export")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> export(@RequestParam(defaultValue = "services") String type) {
        byte[] csv = reportService.exportCsv(type);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"autocare360-" + type + "-report.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}
