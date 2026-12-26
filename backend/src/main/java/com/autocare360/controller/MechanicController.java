package com.autocare360.controller;

import com.autocare360.dto.ApiResponse;
import com.autocare360.dto.ServiceDtos.MechanicResponse;
import com.autocare360.dto.ServiceDtos.ServiceRequestResponse;
import com.autocare360.dto.ServiceDtos.UpdateAvailabilityRequest;
import com.autocare360.enums.Role;
import com.autocare360.exception.ForbiddenException;
import com.autocare360.repository.MechanicProfileRepository;
import com.autocare360.security.SecurityUtils;
import com.autocare360.service.MechanicService;
import com.autocare360.service.ServiceRequestService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/mechanics")
@Tag(name = "Mechanics", description = "Mechanic workload, availability, recommendations, and assigned jobs")
public class MechanicController {

    private final MechanicService mechanicService;
    private final ServiceRequestService srService;
    private final MechanicProfileRepository profileRepository;

    public MechanicController(MechanicService mechanicService, ServiceRequestService srService,
                              MechanicProfileRepository profileRepository) {
        this.mechanicService = mechanicService;
        this.srService = srService;
        this.profileRepository = profileRepository;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE_ADVISOR')")
    public ResponseEntity<ApiResponse<List<MechanicResponse>>> list(
            @RequestParam(required = false) Long serviceRequestId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(mechanicService.listMechanics(false, serviceRequestId)));
    }

    @GetMapping("/available")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE_ADVISOR')")
    public ResponseEntity<ApiResponse<List<MechanicResponse>>> available(
            @RequestParam(required = false) Long serviceRequestId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(mechanicService.listMechanics(true, serviceRequestId)));
    }

    @GetMapping("/me/jobs")
    @PreAuthorize("hasRole('MECHANIC')")
    public ResponseEntity<ApiResponse<List<ServiceRequestResponse>>> myJobs() {
        return ResponseEntity.ok(ApiResponse.ok(srService.getMechanicJobs(SecurityUtils.currentUser())));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE_ADVISOR', 'MECHANIC')")
    public ResponseEntity<ApiResponse<MechanicResponse>> get(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(mechanicService.getMechanic(id)));
    }

    @PatchMapping("/{id}/availability")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE_ADVISOR', 'MECHANIC')")
    public ResponseEntity<ApiResponse<MechanicResponse>> updateAvailability(
            @PathVariable Long id,
            @Valid @RequestBody UpdateAvailabilityRequest req
    ) {
        var user = SecurityUtils.currentUser();
        if (user.getRole() == Role.MECHANIC) {
            var own = profileRepository.findByUserId(user.getId()).orElse(null);
            if (own == null || !own.getId().equals(id)) {
                throw new ForbiddenException("Mechanics can only update their own availability.");
            }
        }
        return ResponseEntity.ok(ApiResponse.ok("Availability updated.",
                mechanicService.updateAvailability(id, req.available())));
    }
}
