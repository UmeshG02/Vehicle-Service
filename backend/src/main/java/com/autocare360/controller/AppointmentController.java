package com.autocare360.controller;

import com.autocare360.dto.ApiResponse;
import com.autocare360.dto.CoreDtos.*;
import com.autocare360.dto.PageResponse;
import com.autocare360.enums.AppointmentStatus;
import com.autocare360.security.SecurityUtils;
import com.autocare360.service.AppointmentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/appointments")
@Tag(name = "Appointments", description = "Slot availability, booking, confirmation, rescheduling, and check-in")
public class AppointmentController {

    private final AppointmentService service;

    public AppointmentController(AppointmentService service) {
        this.service = service;
    }

    @GetMapping("/available-slots")
    public ResponseEntity<ApiResponse<List<AvailableSlotResponse>>> availableSlots(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return ResponseEntity.ok(ApiResponse.ok(service.getAvailableSlots(date)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'SERVICE_ADVISOR', 'ADMIN')")
    public ResponseEntity<ApiResponse<AppointmentResponse>> book(@Valid @RequestBody CreateAppointmentRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Appointment booked successfully.",
                        service.bookAppointment(SecurityUtils.currentUser(), req)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<AppointmentResponse>>> list(
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(service.listAppointments(
                SecurityUtils.currentUser(), status, date, search,
                PageRequest.of(page, size, Sort.by("appointmentDate").descending().and(Sort.by("startTime").descending())))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AppointmentResponse>> get(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(service.getAppointment(SecurityUtils.currentUser(), id)));
    }

    @PatchMapping("/{id}/confirm")
    @PreAuthorize("hasAnyRole('SERVICE_ADVISOR', 'ADMIN')")
    public ResponseEntity<ApiResponse<AppointmentResponse>> confirm(
            @PathVariable Long id,
            @RequestBody(required = false) AppointmentDecisionRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Appointment confirmed.",
                service.confirm(SecurityUtils.currentUser(), id, req)));
    }

    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('SERVICE_ADVISOR', 'ADMIN')")
    public ResponseEntity<ApiResponse<AppointmentResponse>> reject(
            @PathVariable Long id,
            @RequestBody(required = false) AppointmentDecisionRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Appointment rejected.",
                service.reject(SecurityUtils.currentUser(), id, req)));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<AppointmentResponse>> cancel(
            @PathVariable Long id,
            @RequestBody(required = false) AppointmentDecisionRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Appointment cancelled.",
                service.cancel(SecurityUtils.currentUser(), id, req)));
    }

    @PatchMapping("/{id}/reschedule")
    public ResponseEntity<ApiResponse<AppointmentResponse>> reschedule(
            @PathVariable Long id,
            @Valid @RequestBody RescheduleAppointmentRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Appointment rescheduled.",
                service.reschedule(SecurityUtils.currentUser(), id, req)));
    }

    @PatchMapping("/{id}/check-in")
    @PreAuthorize("hasAnyRole('SERVICE_ADVISOR', 'ADMIN')")
    public ResponseEntity<ApiResponse<AppointmentResponse>> checkIn(
            @PathVariable Long id,
            @Valid @RequestBody CheckInRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Vehicle checked in.",
                service.checkIn(SecurityUtils.currentUser(), id, req)));
    }
}
