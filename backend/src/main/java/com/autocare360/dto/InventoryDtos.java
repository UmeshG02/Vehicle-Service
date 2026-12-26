package com.autocare360.dto;

import com.autocare360.enums.InventoryTransactionType;
import com.autocare360.enums.PartCategory;
import com.autocare360.enums.PartUsageStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;

public final class InventoryDtos {

    private InventoryDtos() {}

    public record SparePartRequest(
            @NotBlank @Size(max = 60) String sku,
            @NotBlank @Size(max = 150) String name,
            @NotNull PartCategory category,
            @Size(max = 100) String manufacturer,
            Long supplierId,
            @Size(max = 255) String compatibleVehicleTypes,
            @NotNull @DecimalMin("0.00") BigDecimal purchasePrice,
            @NotNull @DecimalMin("0.00") BigDecimal sellingPrice,
            @DecimalMin("0.00") @DecimalMax("50.00") BigDecimal taxRate,
            @NotNull @Min(0) Integer availableQuantity,
            @NotNull @Min(0) Integer reorderLevel,
            @Size(max = 80) String storageLocation
    ) {}

    public record SparePartResponse(
            Long id,
            String sku,
            String name,
            PartCategory category,
            String manufacturer,
            Long supplierId,
            String supplierName,
            String compatibleVehicleTypes,
            BigDecimal purchasePrice,
            BigDecimal sellingPrice,
            BigDecimal taxRate,
            int availableQuantity,
            int reservedQuantity,
            int unreservedQuantity,
            int reorderLevel,
            String storageLocation,
            boolean lowStock,
            boolean outOfStock,
            boolean active,
            Instant updatedAt
    ) {}

    public record StockAdjustmentRequest(
            @NotNull InventoryTransactionType transactionType,
            @NotNull Integer quantity,
            @Size(max = 500) String notes,
            @Size(max = 120) String referenceKey
    ) {}

    public record InventoryTransactionResponse(
            Long id,
            Long sparePartId,
            String sku,
            String partName,
            Long serviceRequestId,
            String serviceRequestNumber,
            InventoryTransactionType transactionType,
            int quantityDelta,
            int previousAvailable,
            int newAvailable,
            int previousReserved,
            int newReserved,
            BigDecimal unitPrice,
            String performedByName,
            String notes,
            Instant createdAt
    ) {}

    public record ConsumePartRequest(
            @NotNull Long sparePartId,
            @NotNull @Min(1) Integer quantity,
            boolean reserveOnly,
            @Size(max = 100) String idempotencyKey,
            @Size(max = 500) String remarks
    ) {}

    public record ReturnPartRequest(
            @NotNull Long partsUsageId,
            @NotNull @Min(1) Integer quantity,
            @Size(max = 500) String remarks
    ) {}

    public record PartsUsageResponse(
            Long id,
            Long serviceRequestId,
            Long sparePartId,
            String sku,
            String partName,
            PartUsageStatus status,
            int quantity,
            int returnedQuantity,
            int netQuantity,
            BigDecimal unitPriceSnapshot,
            BigDecimal taxRateSnapshot,
            BigDecimal lineTotal,
            String requestedByName,
            String remarks,
            Instant createdAt
    ) {}

    public record SupplierResponse(
            Long id,
            String name,
            String contactPerson,
            String phone,
            String email
    ) {}
}
