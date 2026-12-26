package com.autocare360.controller;

import com.autocare360.dto.ApiResponse;
import com.autocare360.dto.InventoryDtos.*;
import com.autocare360.dto.PageResponse;
import com.autocare360.enums.PartCategory;
import com.autocare360.security.SecurityUtils;
import com.autocare360.service.InventoryService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/parts")
@Tag(name = "Spare Parts Inventory", description = "Catalog management, stock ledger, adjustments, and low-stock alerts")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE_ADVISOR', 'MECHANIC')")
    public ResponseEntity<ApiResponse<PageResponse<SparePartResponse>>> list(
            @RequestParam(required = false) PartCategory category,
            @RequestParam(defaultValue = "false") boolean lowStockOnly,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.listParts(
                category, lowStockOnly, search, PageRequest.of(page, size, Sort.by("name").ascending()))));
    }

    @GetMapping("/low-stock")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE_ADVISOR')")
    public ResponseEntity<ApiResponse<List<SparePartResponse>>> lowStock() {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.listLowStock()));
    }

    @GetMapping("/suppliers")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE_ADVISOR')")
    public ResponseEntity<ApiResponse<List<SupplierResponse>>> suppliers() {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.listSuppliers()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE_ADVISOR', 'MECHANIC')")
    public ResponseEntity<ApiResponse<SparePartResponse>> get(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.getPart(id)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SparePartResponse>> create(@Valid @RequestBody SparePartRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Spare part added.", inventoryService.createPart(SecurityUtils.currentUser(), req)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SparePartResponse>> update(@PathVariable Long id,
                                                               @Valid @RequestBody SparePartRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Spare part updated.",
                inventoryService.updatePart(SecurityUtils.currentUser(), id, req)));
    }

    @PostMapping("/{id}/stock-adjustments")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE_ADVISOR')")
    public ResponseEntity<ApiResponse<SparePartResponse>> adjustStock(
            @PathVariable Long id,
            @Valid @RequestBody StockAdjustmentRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Stock updated.",
                inventoryService.adjustStock(SecurityUtils.currentUser(), id, req)));
    }

    @GetMapping("/{id}/transactions")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE_ADVISOR')")
    public ResponseEntity<ApiResponse<PageResponse<InventoryTransactionResponse>>> transactions(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.getTransactions(id, PageRequest.of(page, size))));
    }
}
