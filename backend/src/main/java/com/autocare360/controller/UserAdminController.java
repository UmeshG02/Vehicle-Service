package com.autocare360.controller;

import com.autocare360.dto.ApiResponse;
import com.autocare360.dto.AuthDtos.*;
import com.autocare360.dto.BillingDtos.AuditLogResponse;
import com.autocare360.dto.BillingDtos.SettingResponse;
import com.autocare360.dto.BillingDtos.UpdateSettingRequest;
import com.autocare360.dto.PageResponse;
import com.autocare360.entity.SystemSetting;
import com.autocare360.enums.Role;
import com.autocare360.exception.ResourceNotFoundException;
import com.autocare360.repository.AuditLogRepository;
import com.autocare360.repository.MechanicProfileRepository;
import com.autocare360.repository.SystemSettingRepository;
import com.autocare360.repository.UserRepository;
import com.autocare360.security.SecurityUtils;
import com.autocare360.service.AuditService;
import com.autocare360.service.AuthService;
import com.autocare360.service.DtoMapper;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Users & Admin", description = "Profile management, staff provisioning, audit logs, and system settings")
public class UserAdminController {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final MechanicProfileRepository mechanicProfileRepository;
    private final AuditLogRepository auditLogRepository;
    private final SystemSettingRepository settingRepository;
    private final AuditService auditService;
    private final DtoMapper mapper;

    public UserAdminController(
            AuthService authService,
            UserRepository userRepository,
            MechanicProfileRepository mechanicProfileRepository,
            AuditLogRepository auditLogRepository,
            SystemSettingRepository settingRepository,
            AuditService auditService,
            DtoMapper mapper
    ) {
        this.authService = authService;
        this.userRepository = userRepository;
        this.mechanicProfileRepository = mechanicProfileRepository;
        this.auditLogRepository = auditLogRepository;
        this.settingRepository = settingRepository;
        this.auditService = auditService;
        this.mapper = mapper;
    }

    @GetMapping("/users/me")
    public ResponseEntity<ApiResponse<UserResponse>> getMe() {
        return ResponseEntity.ok(ApiResponse.ok(authService.getProfile(SecurityUtils.currentUserId())));
    }

    @PutMapping("/users/me")
    public ResponseEntity<ApiResponse<UserResponse>> updateMe(@Valid @RequestBody UpdateProfileRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Profile updated.",
                authService.updateProfile(SecurityUtils.currentUserId(), req)));
    }

    @GetMapping("/customers")
    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICE_ADVISOR')")
    public ResponseEntity<ApiResponse<PageResponse<UserResponse>>> listCustomersForStaff(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        String clean = (search == null || search.isBlank()) ? null : search.trim();
        Page<UserResponse> result = userRepository
                .searchUsers(Role.CUSTOMER, clean, PageRequest.of(page, size, Sort.by("createdAt").descending()))
                .map(u -> mapper.toUserResponse(u, null));
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(result)));
    }

    @GetMapping("/admin/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<UserResponse>>> listUsers(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        String clean = (search == null || search.isBlank()) ? null : search.trim();
        Page<UserResponse> result = userRepository
                .searchUsers(role, clean, PageRequest.of(page, size, Sort.by("createdAt").descending()))
                .map(u -> mapper.toUserResponse(u, mechanicProfileRepository.findByUserId(u.getId()).orElse(null)));
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(result)));
    }

    @PostMapping("/admin/staff")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> createStaff(@Valid @RequestBody CreateStaffRequest req) {
        var actor = SecurityUtils.currentUser();
        UserResponse created = authService.createStaff(actor.getId(), actor.getEmail(), req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Staff account provisioned.", created));
    }

    @PatchMapping("/admin/users/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserStatusRequest req
    ) {
        var actor = SecurityUtils.currentUser();
        UserResponse updated = authService.updateUserStatus(actor.getId(), actor.getEmail(), id, req.active());
        return ResponseEntity.ok(ApiResponse.ok("User status updated.", updated));
    }

    @GetMapping("/admin/audit-logs")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<AuditLogResponse>>> auditLogs(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        Page<AuditLogResponse> res = auditLogRepository.searchLogs(
                blankToNull(action), blankToNull(entityType), blankToNull(search), PageRequest.of(page, size))
                .map(a -> new AuditLogResponse(a.getId(), a.getActor() != null ? a.getActor().getId() : null,
                        a.getActorEmail(), a.getAction(), a.getEntityType(), a.getEntityId(),
                        a.getDetails(), a.getCreatedAt()));
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(res)));
    }

    @GetMapping("/admin/settings")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<SettingResponse>>> listSettings() {
        List<SettingResponse> list = settingRepository.findAll().stream()
                .map(s -> new SettingResponse(s.getSettingKey(), s.getSettingValue(), s.getDescription()))
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(list));
    }

    @PutMapping("/admin/settings/{key}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SettingResponse>> updateSetting(
            @PathVariable String key,
            @Valid @RequestBody UpdateSettingRequest req
    ) {
        var actor = SecurityUtils.currentUser();
        SystemSetting s = settingRepository.findBySettingKey(key)
                .orElseThrow(() -> new ResourceNotFoundException("Setting not found: " + key));
        String old = s.getSettingValue();
        s.setSettingValue(req.value().trim());
        s.setUpdatedBy(userRepository.getReferenceById(actor.getId()));
        settingRepository.save(s);
        auditService.log(actor.getId(), actor.getEmail(), "SETTING_UPDATED", "SETTING", s.getId(),
                key + ": " + old + " -> " + s.getSettingValue());
        return ResponseEntity.ok(ApiResponse.ok("Setting saved.",
                new SettingResponse(s.getSettingKey(), s.getSettingValue(), s.getDescription())));
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
