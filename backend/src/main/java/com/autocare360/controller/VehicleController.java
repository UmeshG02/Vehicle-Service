package com.autocare360.controller;

import com.autocare360.dto.ApiResponse;
import com.autocare360.dto.CoreDtos.VehicleRequest;
import com.autocare360.dto.CoreDtos.VehicleResponse;
import com.autocare360.dto.PageResponse;
import com.autocare360.dto.ServiceDtos.ServiceHistoryEntryResponse;
import com.autocare360.enums.VehicleType;
import com.autocare360.security.SecurityUtils;
import com.autocare360.service.VehicleService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/vehicles")
@Tag(name = "Vehicles", description = "Vehicle registration, updates, archival, and digital service history")
public class VehicleController {

    private final VehicleService vehicleService;

    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<VehicleResponse>> create(@Valid @RequestBody VehicleRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Vehicle registered successfully.",
                        vehicleService.createVehicle(SecurityUtils.currentUser(), req)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<VehicleResponse>>> list(
            @RequestParam(required = false) VehicleType vehicleType,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "false") boolean includeArchived,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(vehicleService.listVehicles(
                SecurityUtils.currentUser(), vehicleType, search, includeArchived,
                PageRequest.of(page, size, Sort.by("createdAt").descending()))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<VehicleResponse>> get(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(vehicleService.getVehicle(SecurityUtils.currentUser(), id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<VehicleResponse>> update(@PathVariable Long id,
                                                             @Valid @RequestBody VehicleRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Vehicle updated.",
                vehicleService.updateVehicle(SecurityUtils.currentUser(), id, req)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteOrArchive(@PathVariable Long id) {
        vehicleService.archiveOrDeleteVehicle(SecurityUtils.currentUser(), id);
        return ResponseEntity.ok(ApiResponse.message("Vehicle removed or archived (if service history exists)."));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<ApiResponse<List<ServiceHistoryEntryResponse>>> history(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(vehicleService.getVehicleHistory(SecurityUtils.currentUser(), id)));
    }
}
