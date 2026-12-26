package com.autocare360.controller;

import com.autocare360.dto.ApiResponse;
import com.autocare360.dto.BillingDtos.*;
import com.autocare360.dto.PageResponse;
import com.autocare360.entity.Notification;
import com.autocare360.enums.ReminderStatus;
import com.autocare360.exception.ForbiddenException;
import com.autocare360.exception.ResourceNotFoundException;
import com.autocare360.repository.NotificationRepository;
import com.autocare360.security.SecurityUtils;
import com.autocare360.service.FeedbackService;
import com.autocare360.service.ReminderService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Reminders, Feedback & Notifications", description = "Maintenance reminders, customer reviews, and live in-app notifications")
public class ReminderFeedbackNotificationController {

    private final ReminderService reminderService;
    private final FeedbackService feedbackService;
    private final NotificationRepository notificationRepository;

    public ReminderFeedbackNotificationController(
            ReminderService reminderService,
            FeedbackService feedbackService,
            NotificationRepository notificationRepository
    ) {
        this.reminderService = reminderService;
        this.feedbackService = feedbackService;
        this.notificationRepository = notificationRepository;
    }

    // Reminders
    @GetMapping("/reminders")
    public ResponseEntity<ApiResponse<List<ReminderResponse>>> listReminders(
            @RequestParam(required = false) Long vehicleId,
            @RequestParam(required = false) ReminderStatus status
    ) {
        return ResponseEntity.ok(ApiResponse.ok(reminderService.listReminders(SecurityUtils.currentUser(), vehicleId, status)));
    }

    @PostMapping("/reminders")
    public ResponseEntity<ApiResponse<ReminderResponse>> createReminder(@Valid @RequestBody CreateReminderRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Maintenance reminder created.",
                        reminderService.createReminder(SecurityUtils.currentUser(), req)));
    }

    @PatchMapping("/reminders/{id}/status")
    public ResponseEntity<ApiResponse<ReminderResponse>> updateReminderStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateReminderStatusRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Reminder status updated.",
                reminderService.updateStatus(SecurityUtils.currentUser(), id, req.status())));
    }

    @PostMapping("/reminders/process-scheduled")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> runReminderCheck() {
        int dispatched = reminderService.processScheduledReminders();
        return ResponseEntity.ok(ApiResponse.ok("Scheduled reminder scan completed.", Map.of("notificationsSent", dispatched)));
    }

    // Feedback
    @PostMapping("/feedback")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<FeedbackResponse>> submitFeedback(@Valid @RequestBody CreateFeedbackRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Thank you for your feedback.",
                        feedbackService.submitFeedback(SecurityUtils.currentUser(), req)));
    }

    @GetMapping("/feedback")
    public ResponseEntity<ApiResponse<PageResponse<FeedbackResponse>>> listFeedback(
            @RequestParam(required = false) Integer minRating,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(feedbackService.listFeedback(
                SecurityUtils.currentUser(), minRating, PageRequest.of(page, size))));
    }

    @PutMapping("/feedback/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<FeedbackResponse>> updateFeedback(
            @PathVariable Long id,
            @Valid @RequestBody UpdateFeedbackRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Feedback updated.",
                feedbackService.updateFeedback(SecurityUtils.currentUser(), id, req)));
    }

    // Notifications
    @GetMapping("/notifications")
    public ResponseEntity<ApiResponse<PageResponse<NotificationResponse>>> listNotifications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        Page<NotificationResponse> p = notificationRepository
                .findByUserIdOrderByCreatedAtDesc(SecurityUtils.currentUserId(), PageRequest.of(page, size))
                .map(n -> new NotificationResponse(n.getId(), n.getEventType(), n.getTitle(), n.getMessage(),
                        n.getEntityType(), n.getEntityId(), n.getLinkUrl(), n.isReadFlag(), n.getCreatedAt()));
        return ResponseEntity.ok(ApiResponse.ok(PageResponse.from(p)));
    }

    @GetMapping("/notifications/unread-count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> unreadCount() {
        long count = notificationRepository.countByUserIdAndReadFlagFalse(SecurityUtils.currentUserId());
        return ResponseEntity.ok(ApiResponse.ok(Map.of("unreadCount", count)));
    }

    @PatchMapping("/notifications/{id}/read")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> markRead(@PathVariable Long id) {
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        if (!n.getUser().getId().equals(SecurityUtils.currentUserId())) {
            throw new ForbiddenException("Unauthorized notification access.");
        }
        n.setReadFlag(true);
        n.setReadAt(Instant.now());
        notificationRepository.save(n);
        return ResponseEntity.ok(ApiResponse.message("Marked as read."));
    }

    @PatchMapping("/notifications/read-all")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> markAllRead() {
        notificationRepository.markAllRead(SecurityUtils.currentUserId(), Instant.now());
        return ResponseEntity.ok(ApiResponse.message("All notifications marked as read."));
    }
}
