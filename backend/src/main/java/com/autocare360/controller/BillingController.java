package com.autocare360.controller;

import com.autocare360.dto.ApiResponse;
import com.autocare360.dto.BillingDtos.InvoiceResponse;
import com.autocare360.dto.BillingDtos.PaymentResponse;
import com.autocare360.dto.BillingDtos.RecordPaymentRequest;
import com.autocare360.dto.PageResponse;
import com.autocare360.enums.PaymentStatus;
import com.autocare360.security.SecurityUtils;
import com.autocare360.service.BillingService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/invoices")
@Tag(name = "Billing & Invoices", description = "Invoice listing, PDF download, and simulated/offline payment recording")
public class BillingController {

    private final BillingService billingService;

    public BillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<InvoiceResponse>>> list(
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(billingService.listInvoices(
                SecurityUtils.currentUser(), status, search,
                PageRequest.of(page, size, Sort.by("createdAt").descending()))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<InvoiceResponse>> get(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(billingService.getInvoice(SecurityUtils.currentUser(), id)));
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable Long id) {
        InvoiceResponse inv = billingService.getInvoice(SecurityUtils.currentUser(), id);
        byte[] bytes = billingService.getInvoicePdf(SecurityUtils.currentUser(), id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + inv.invoiceNumber() + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(bytes);
    }

    @PostMapping("/{id}/payments")
    @PreAuthorize("hasAnyRole('SERVICE_ADVISOR', 'ADMIN')")
    public ResponseEntity<ApiResponse<PaymentResponse>> recordPayment(
            @PathVariable Long id,
            @Valid @RequestBody RecordPaymentRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Payment recorded (offline/simulated).",
                        billingService.recordPayment(SecurityUtils.currentUser(), id, req)));
    }

    @GetMapping("/{id}/payments")
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> listPayments(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(billingService.listPayments(SecurityUtils.currentUser(), id)));
    }
}
