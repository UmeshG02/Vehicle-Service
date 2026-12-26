package com.autocare360.service;

import com.autocare360.config.AppProperties;
import com.autocare360.dto.InventoryDtos.*;
import com.autocare360.dto.PageResponse;
import com.autocare360.entity.*;
import com.autocare360.enums.*;
import com.autocare360.exception.BadRequestException;
import com.autocare360.exception.ConflictException;
import com.autocare360.exception.ResourceNotFoundException;
import com.autocare360.repository.*;
import com.autocare360.security.CustomUserDetails;
import com.autocare360.util.MoneyUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class InventoryService {

    private final SparePartRepository partRepository;
    private final SupplierRepository supplierRepository;
    private final InventoryTransactionRepository txRepository;
    private final PartsUsageRepository usageRepository;
    private final ServiceRequestService srService;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final DtoMapper mapper;
    private final AppProperties properties;

    public InventoryService(
            SparePartRepository partRepository,
            SupplierRepository supplierRepository,
            InventoryTransactionRepository txRepository,
            PartsUsageRepository usageRepository,
            ServiceRequestService srService,
            UserRepository userRepository,
            NotificationService notificationService,
            AuditService auditService,
            DtoMapper mapper,
            AppProperties properties
    ) {
        this.partRepository = partRepository;
        this.supplierRepository = supplierRepository;
        this.txRepository = txRepository;
        this.usageRepository = usageRepository;
        this.srService = srService;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.mapper = mapper;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public PageResponse<SparePartResponse> listParts(PartCategory category, boolean lowStockOnly,
                                                     String search, Pageable pageable) {
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<SparePart> page = partRepository.searchParts(category, lowStockOnly, cleanSearch, pageable);
        return PageResponse.from(page.map(mapper::toSparePartResponse));
    }

    @Transactional(readOnly = true)
    public List<SparePartResponse> listLowStock() {
        return partRepository.findLowStockParts().stream().map(mapper::toSparePartResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<SupplierResponse> listSuppliers() {
        return supplierRepository.findAll().stream()
                .map(s -> new SupplierResponse(s.getId(), s.getName(), s.getContactPerson(), s.getPhone(), s.getEmail()))
                .toList();
    }

    @Transactional(readOnly = true)
    public SparePartResponse getPart(Long id) {
        return mapper.toSparePartResponse(findOrThrow(id));
    }

    @Transactional
    public SparePartResponse createPart(CustomUserDetails actor, SparePartRequest req) {
        String sku = req.sku().trim().toUpperCase();
        if (partRepository.existsBySkuIgnoreCase(sku)) {
            throw new ConflictException("A spare part with SKU " + sku + " already exists.");
        }
        SparePart p = new SparePart();
        applyFields(p, req, sku);
        p.setAvailableQuantity(req.availableQuantity());
        p.setReservedQuantity(0);
        p = partRepository.save(p);

        if (p.getAvailableQuantity() > 0) {
            User u = userRepository.getReferenceById(actor.getId());
            recordTx(p, null, InventoryTransactionType.STOCK_IN, p.getAvailableQuantity(),
                    0, p.getAvailableQuantity(), 0, 0, p.getPurchasePrice(), null, u, "Initial stock on creation");
        }
        auditService.log(actor.getId(), actor.getEmail(), "PART_CREATED", "SPARE_PART", p.getId(),
                "Created SKU " + sku + " qty=" + p.getAvailableQuantity());
        return mapper.toSparePartResponse(p);
    }

    @Transactional
    public SparePartResponse updatePart(CustomUserDetails actor, Long id, SparePartRequest req) {
        SparePart p = findOrThrow(id);
        String sku = req.sku().trim().toUpperCase();
        if (!p.getSku().equalsIgnoreCase(sku) && partRepository.existsBySkuIgnoreCase(sku)) {
            throw new ConflictException("Another spare part already uses SKU " + sku + ".");
        }
        applyFields(p, req, sku);
        p = partRepository.save(p);
        auditService.log(actor.getId(), actor.getEmail(), "PART_UPDATED", "SPARE_PART", p.getId(),
                "Updated metadata for SKU " + sku);
        return mapper.toSparePartResponse(p);
    }

    @Transactional
    public SparePartResponse adjustStock(CustomUserDetails actor, Long partId, StockAdjustmentRequest req) {
        SparePart p = findOrThrow(partId);
        int prevAvail = p.getAvailableQuantity();
        int prevRes = p.getReservedQuantity();
        int newAvail = prevAvail;
        int newRes = prevRes;
        int qty = req.quantity();

        switch (req.transactionType()) {
            case STOCK_IN -> {
                if (qty <= 0) throw new BadRequestException("Stock-in quantity must be positive.");
                newAvail = prevAvail + qty;
            }
            case STOCK_OUT -> {
                if (qty <= 0) throw new BadRequestException("Stock-out quantity must be positive.");
                if (prevAvail - prevRes < qty) {
                    throw new ConflictException("Insufficient unreserved stock. Available: " + (prevAvail - prevRes));
                }
                newAvail = prevAvail - qty;
            }
            case ADJUSTMENT -> {
                newAvail = prevAvail + qty;
                if (newAvail < 0) {
                    throw new ConflictException("Stock adjustment would result in negative inventory.");
                }
                if (newAvail < prevRes) {
                    throw new ConflictException("Cannot reduce physical stock below reserved quantity (" + prevRes + ").");
                }
            }
            default -> throw new BadRequestException("Use service-request part endpoints for RESERVATION/RETURN operations.");
        }

        p.setAvailableQuantity(newAvail);
        p.setReservedQuantity(newRes);
        p = partRepository.save(p);

        User u = userRepository.getReferenceById(actor.getId());
        recordTx(p, null, req.transactionType(), qty, prevAvail, newAvail, prevRes, newRes,
                req.transactionType() == InventoryTransactionType.STOCK_IN ? p.getPurchasePrice() : p.getSellingPrice(),
                req.referenceKey(), u, req.notes());

        auditService.log(actor.getId(), actor.getEmail(), "INVENTORY_ADJUSTED", "SPARE_PART", p.getId(),
                req.transactionType() + " qty=" + qty + " (" + prevAvail + " -> " + newAvail + ")");
        checkLowStockAlert(p);
        return mapper.toSparePartResponse(p);
    }

    @Transactional
    public PartsUsageResponse consumeOrReservePart(CustomUserDetails actor, Long srId, ConsumePartRequest req) {
        // Idempotency check prevents duplicate inventory deduction on retried requests.
        if (req.idempotencyKey() != null && !req.idempotencyKey().isBlank()) {
            Optional<PartsUsage> existing = usageRepository.findByIdempotencyKey(req.idempotencyKey().trim());
            if (existing.isPresent()) {
                return mapper.toPartsUsageResponse(existing.get());
            }
        }

        ServiceRequest sr = srService.findAndAuthorize(actor, srId);
        if (sr.getStatus() == ServiceRequestStatus.DELIVERED || sr.getStatus() == ServiceRequestStatus.CANCELLED) {
            throw new BadRequestException("Cannot allocate parts to a closed service request.");
        }
        if (sr.getApprovalStatus() != ApprovalStatus.APPROVED && sr.getApprovalStatus() != ApprovalStatus.NOT_REQUIRED) {
            throw new BadRequestException("Cannot reserve or consume parts before customer approves the estimate.");
        }

        SparePart p = findOrThrow(req.sparePartId());
        int prevAvail = p.getAvailableQuantity();
        int prevRes = p.getReservedQuantity();
        int qty = req.quantity();

        if (p.getUnreservedQuantity() < qty) {
            throw new ConflictException("Insufficient available stock for " + p.getName()
                    + ". Unreserved stock: " + p.getUnreservedQuantity() + ", requested: " + qty + ".");
        }

        User u = userRepository.getReferenceById(actor.getId());
        PartUsageStatus status;
        if (req.reserveOnly()) {
            p.setReservedQuantity(prevRes + qty);
            status = PartUsageStatus.RESERVED;
            recordTx(p, sr, InventoryTransactionType.RESERVATION, qty,
                    prevAvail, prevAvail, prevRes, prevRes + qty,
                    p.getSellingPrice(), req.idempotencyKey(), u, req.remarks());
        } else {
            p.setAvailableQuantity(prevAvail - qty);
            status = PartUsageStatus.ISSUED;
            recordTx(p, sr, InventoryTransactionType.STOCK_OUT, -qty,
                    prevAvail, prevAvail - qty, prevRes, prevRes,
                    p.getSellingPrice(), req.idempotencyKey(), u, req.remarks());
        }
        p = partRepository.save(p);

        PartsUsage usage = new PartsUsage();
        usage.setServiceRequest(sr);
        usage.setSparePart(p);
        usage.setStatus(status);
        usage.setQuantity(qty);
        usage.setReturnedQuantity(0);
        // Snapshot selling price & tax rate so historical invoices never drift when catalog prices change.
        usage.setUnitPriceSnapshot(MoneyUtil.scale(p.getSellingPrice()));
        BigDecimal taxRate = p.getTaxRate() != null ? p.getTaxRate() : properties.getBilling().getDefaultTaxRate();
        usage.setTaxRateSnapshot(MoneyUtil.scale(taxRate));
        usage.setIdempotencyKey(req.idempotencyKey() != null && !req.idempotencyKey().isBlank()
                ? req.idempotencyKey().trim() : null);
        usage.setRequestedBy(u);
        usage.setRemarks(req.remarks());
        usage = usageRepository.save(usage);

        checkLowStockAlert(p);
        return mapper.toPartsUsageResponse(usage);
    }

    @Transactional
    public PartsUsageResponse returnPart(CustomUserDetails actor, Long srId, ReturnPartRequest req) {
        ServiceRequest sr = srService.findAndAuthorize(actor, srId);
        if (sr.getStatus() == ServiceRequestStatus.DELIVERED) {
            throw new BadRequestException("Cannot return parts after vehicle delivery.");
        }
        PartsUsage usage = usageRepository.findById(req.partsUsageId())
                .orElseThrow(() -> new ResourceNotFoundException("Parts usage record not found."));
        if (!usage.getServiceRequest().getId().equals(srId)) {
            throw new BadRequestException("Parts usage record does not belong to this service request.");
        }
        int remaining = usage.getNetQuantity();
        if (req.quantity() > remaining) {
            throw new BadRequestException("Cannot return " + req.quantity() + " unit(s); only " + remaining + " remaining.");
        }

        SparePart p = usage.getSparePart();
        int prevAvail = p.getAvailableQuantity();
        int prevRes = p.getReservedQuantity();
        User u = userRepository.getReferenceById(actor.getId());

        if (usage.getStatus() == PartUsageStatus.RESERVED) {
            p.setReservedQuantity(Math.max(0, prevRes - req.quantity()));
            recordTx(p, sr, InventoryTransactionType.RESERVATION_RELEASE, -req.quantity(),
                    prevAvail, prevAvail, prevRes, p.getReservedQuantity(),
                    usage.getUnitPriceSnapshot(), null, u, req.remarks());
        } else {
            p.setAvailableQuantity(prevAvail + req.quantity());
            recordTx(p, sr, InventoryTransactionType.RETURN, req.quantity(),
                    prevAvail, p.getAvailableQuantity(), prevRes, prevRes,
                    usage.getUnitPriceSnapshot(), null, u, req.remarks());
        }
        partRepository.save(p);

        usage.setReturnedQuantity(usage.getReturnedQuantity() + req.quantity());
        usage.setStatus(usage.getNetQuantity() == 0 ? PartUsageStatus.RETURNED : PartUsageStatus.PARTIALLY_RETURNED);
        usage = usageRepository.save(usage);
        return mapper.toPartsUsageResponse(usage);
    }

    @Transactional(readOnly = true)
    public List<PartsUsageResponse> listPartsForServiceRequest(CustomUserDetails user, Long srId) {
        srService.findAndAuthorize(user, srId);
        return usageRepository.findByServiceRequestIdOrderByCreatedAtAsc(srId).stream()
                .map(mapper::toPartsUsageResponse).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<InventoryTransactionResponse> getTransactions(Long partId, Pageable pageable) {
        return PageResponse.from(txRepository.findBySparePartIdOrderByCreatedAtDesc(partId, pageable)
                .map(mapper::toInvTxResponse));
    }

    private SparePart findOrThrow(Long id) {
        return partRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Spare part not found."));
    }

    private void applyFields(SparePart p, SparePartRequest req, String sku) {
        p.setSku(sku);
        p.setName(req.name().trim());
        p.setCategory(req.category());
        p.setManufacturer(req.manufacturer());
        if (req.supplierId() != null) {
            Supplier s = supplierRepository.findById(req.supplierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Supplier not found."));
            p.setSupplier(s);
        } else {
            p.setSupplier(null);
        }
        p.setCompatibleVehicleTypes(req.compatibleVehicleTypes());
        p.setPurchasePrice(MoneyUtil.scale(req.purchasePrice()));
        p.setSellingPrice(MoneyUtil.scale(req.sellingPrice()));
        p.setTaxRate(req.taxRate() != null ? MoneyUtil.scale(req.taxRate()) : null);
        p.setReorderLevel(req.reorderLevel());
        p.setStorageLocation(req.storageLocation());
    }

    private void recordTx(SparePart p, ServiceRequest sr, InventoryTransactionType type, int delta,
                          int prevAvail, int newAvail, int prevRes, int newRes,
                          BigDecimal unitPrice, String refKey, User actor, String notes) {
        InventoryTransaction tx = new InventoryTransaction();
        tx.setSparePart(p);
        tx.setServiceRequest(sr);
        tx.setTransactionType(type);
        tx.setQuantityDelta(delta);
        tx.setPreviousAvailable(prevAvail);
        tx.setNewAvailable(newAvail);
        tx.setPreviousReserved(prevRes);
        tx.setNewReserved(newRes);
        tx.setUnitPrice(unitPrice);
        tx.setReferenceKey(refKey);
        tx.setPerformedBy(actor);
        tx.setNotes(notes);
        txRepository.save(tx);
    }

    private void checkLowStockAlert(SparePart p) {
        if (p.getAvailableQuantity() <= p.getReorderLevel()) {
            notificationService.notifyRole(Role.ADMIN, "LOW_STOCK",
                    "Low Stock Alert: " + p.getSku(),
                    p.getName() + " has only " + p.getAvailableQuantity() + " unit(s) left (reorder level: "
                            + p.getReorderLevel() + ").",
                    "SPARE_PART", p.getId(), "/admin/inventory");
        }
    }
}
