package com.autocare360.controller;

import com.autocare360.dto.ApiResponse;
import com.autocare360.dto.CoreDtos.*;
import com.autocare360.entity.ServiceType;
import com.autocare360.exception.ConflictException;
import com.autocare360.exception.ResourceNotFoundException;
import com.autocare360.repository.ServiceTypeRepository;
import com.autocare360.security.SecurityUtils;
import com.autocare360.service.AuditService;
import com.autocare360.service.DtoMapper;
import com.autocare360.util.MoneyUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/service-types")
@Tag(name = "Service Types", description = "Service catalog categories and pricing")
public class ServiceTypeController {

    private final ServiceTypeRepository repository;
    private final AuditService auditService;
    private final DtoMapper mapper;

    public ServiceTypeController(ServiceTypeRepository repository, AuditService auditService, DtoMapper mapper) {
        this.repository = repository;
        this.auditService = auditService;
        this.mapper = mapper;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ServiceTypeResponse>>> list(
            @RequestParam(defaultValue = "true") boolean activeOnly
    ) {
        List<ServiceType> list = activeOnly
                ? repository.findByActiveTrueOrderByNameAsc()
                : repository.findAllByOrderByNameAsc();
        return ResponseEntity.ok(ApiResponse.ok(list.stream().map(mapper::toServiceTypeResponse).toList()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ServiceTypeResponse>> get(@PathVariable Long id) {
        ServiceType st = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service type not found."));
        return ResponseEntity.ok(ApiResponse.ok(mapper.toServiceTypeResponse(st)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ServiceTypeResponse>> create(@Valid @RequestBody ServiceTypeRequest req) {
        if (repository.existsByNameIgnoreCase(req.name().trim())) {
            throw new ConflictException("Service type already exists: " + req.name());
        }
        ServiceType st = new ServiceType();
        apply(st, req);
        st.setActive(true);
        st = repository.save(st);
        var actor = SecurityUtils.currentUser();
        auditService.log(actor.getId(), actor.getEmail(), "SERVICE_TYPE_CREATED", "SERVICE_TYPE", st.getId(), st.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Service type created.", mapper.toServiceTypeResponse(st)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ServiceTypeResponse>> update(@PathVariable Long id,
                                                                 @Valid @RequestBody ServiceTypeRequest req) {
        ServiceType st = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service type not found."));
        apply(st, req);
        st = repository.save(st);
        var actor = SecurityUtils.currentUser();
        auditService.log(actor.getId(), actor.getEmail(), "SERVICE_TYPE_UPDATED", "SERVICE_TYPE", st.getId(), st.getName());
        return ResponseEntity.ok(ApiResponse.ok("Service type updated.", mapper.toServiceTypeResponse(st)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ServiceTypeResponse>> toggleStatus(@PathVariable Long id,
                                                                       @Valid @RequestBody UpdateStatusRequest req) {
        ServiceType st = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service type not found."));
        st.setActive(req.active());
        st = repository.save(st);
        return ResponseEntity.ok(ApiResponse.ok("Status updated.", mapper.toServiceTypeResponse(st)));
    }

    private void apply(ServiceType st, ServiceTypeRequest req) {
        st.setName(req.name().trim());
        st.setDescription(req.description());
        st.setEstimatedDurationMinutes(req.estimatedDurationMinutes());
        st.setBasePrice(MoneyUtil.scale(req.basePrice()));
        st.setDefaultIntervalDays(req.defaultIntervalDays());
        st.setDefaultIntervalKm(req.defaultIntervalKm());
        st.setTaxRate(req.taxRate() != null ? MoneyUtil.scale(req.taxRate()) : null);
        st.setRecommendedSpecialization(req.recommendedSpecialization());
    }
}
