package com.autocare360.service;

import com.autocare360.config.AppProperties;
import com.autocare360.dto.BillingDtos.*;
import com.autocare360.entity.MaintenanceReminder;
import com.autocare360.entity.ServiceType;
import com.autocare360.entity.Vehicle;
import com.autocare360.enums.ReminderStatus;
import com.autocare360.enums.Role;
import com.autocare360.exception.ConflictException;
import com.autocare360.exception.ForbiddenException;
import com.autocare360.exception.ResourceNotFoundException;
import com.autocare360.repository.MaintenanceReminderRepository;
import com.autocare360.repository.ServiceTypeRepository;
import com.autocare360.repository.VehicleRepository;
import com.autocare360.security.CustomUserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;

@Service
public class ReminderService {

    private final MaintenanceReminderRepository reminderRepository;
    private final VehicleRepository vehicleRepository;
    private final ServiceTypeRepository serviceTypeRepository;
    private final NotificationService notificationService;
    private final DtoMapper mapper;
    private final AppProperties properties;

    public ReminderService(
            MaintenanceReminderRepository reminderRepository,
            VehicleRepository vehicleRepository,
            ServiceTypeRepository serviceTypeRepository,
            NotificationService notificationService,
            DtoMapper mapper,
            AppProperties properties
    ) {
        this.reminderRepository = reminderRepository;
        this.vehicleRepository = vehicleRepository;
        this.serviceTypeRepository = serviceTypeRepository;
        this.notificationService = notificationService;
        this.mapper = mapper;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public List<ReminderResponse> listReminders(CustomUserDetails user, Long vehicleId, ReminderStatus status) {
        Long customerFilter = user.getRole() == Role.CUSTOMER ? user.getId() : null;
        return reminderRepository.findFiltered(customerFilter, vehicleId, status).stream()
                .map(mapper::toReminderResponse).toList();
    }

    @Transactional
    public ReminderResponse createReminder(CustomUserDetails user, CreateReminderRequest req) {
        Vehicle v = vehicleRepository.findById(req.vehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found."));
        if (user.getRole() == Role.CUSTOMER && !v.getOwner().getId().equals(user.getId())) {
            throw new ForbiddenException("You can only create reminders for your own vehicles.");
        }
        String type = req.reminderType().trim();
        if (reminderRepository.existsByVehicleIdAndReminderTypeAndDueDate(v.getId(), type, req.dueDate())) {
            throw new ConflictException("A reminder of this type and due date already exists for this vehicle.");
        }
        ServiceType st = req.serviceTypeId() != null
                ? serviceTypeRepository.findById(req.serviceTypeId()).orElse(null)
                : null;

        MaintenanceReminder r = new MaintenanceReminder();
        r.setVehicle(v);
        r.setCustomer(v.getOwner());
        r.setServiceType(st);
        r.setReminderType(type);
        r.setDueDate(req.dueDate());
        r.setDueOdometer(req.dueOdometer());
        r.setStatus(computeStatus(req.dueDate()));
        r.setNotes(req.notes());
        return mapper.toReminderResponse(reminderRepository.save(r));
    }

    @Transactional
    public ReminderResponse updateStatus(CustomUserDetails user, Long id, ReminderStatus newStatus) {
        MaintenanceReminder r = reminderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reminder not found."));
        if (user.getRole() == Role.CUSTOMER && !r.getCustomer().getId().equals(user.getId())) {
            throw new ForbiddenException("You are not authorized to update this reminder.");
        }
        r.setStatus(newStatus);
        return mapper.toReminderResponse(reminderRepository.save(r));
    }

    /**
     * Evaluates active reminders, updates statuses (UPCOMING -> DUE -> OVERDUE),
     * and dispatches non-duplicated in-app notifications.
     */
    @Transactional
    public int processScheduledReminders() {
        LocalDate today = LocalDate.now();
        int leadDays = properties.getNotifications().getReminderLeadDays();
        LocalDate upcomingThreshold = today.plusDays(leadDays);
        int sent = 0;

        List<MaintenanceReminder> active = reminderRepository.findByStatusIn(
                EnumSet.of(ReminderStatus.UPCOMING, ReminderStatus.DUE, ReminderStatus.OVERDUE));

        for (MaintenanceReminder r : active) {
            ReminderStatus target = computeStatus(r.getDueDate());
            if (r.getStatus() != target) {
                r.setStatus(target);
            }
            if (r.getDueDate().isBefore(today) && !r.isNotifiedOverdue()) {
                notificationService.notifyUser(r.getCustomer(), "MAINTENANCE_DUE",
                        "Maintenance Overdue: " + r.getReminderType(),
                        r.getVehicle().getRegistrationNumber() + " maintenance was due on " + r.getDueDate() + ".",
                        "REMINDER", r.getId(), "/customer/reminders");
                r.setNotifiedOverdue(true);
                r.setLastNotifiedAt(Instant.now());
                sent++;
            } else if (r.getDueDate().equals(today) && !r.isNotifiedDue()) {
                notificationService.notifyUser(r.getCustomer(), "MAINTENANCE_DUE",
                        "Maintenance Due Today: " + r.getReminderType(),
                        r.getVehicle().getRegistrationNumber() + " is due for " + r.getReminderType() + " today.",
                        "REMINDER", r.getId(), "/customer/reminders");
                r.setNotifiedDue(true);
                r.setLastNotifiedAt(Instant.now());
                sent++;
            } else if (!r.getDueDate().isBefore(today) && !r.getDueDate().isAfter(upcomingThreshold)
                    && !r.isNotifiedUpcoming()) {
                notificationService.notifyUser(r.getCustomer(), "MAINTENANCE_DUE",
                        "Upcoming Maintenance: " + r.getReminderType(),
                        r.getVehicle().getRegistrationNumber() + " has upcoming maintenance due on " + r.getDueDate() + ".",
                        "REMINDER", r.getId(), "/customer/reminders");
                r.setNotifiedUpcoming(true);
                r.setLastNotifiedAt(Instant.now());
                sent++;
            }
            reminderRepository.save(r);
        }
        return sent;
    }

    private ReminderStatus computeStatus(LocalDate dueDate) {
        LocalDate today = LocalDate.now();
        if (dueDate.isBefore(today)) return ReminderStatus.OVERDUE;
        if (dueDate.equals(today)) return ReminderStatus.DUE;
        return ReminderStatus.UPCOMING;
    }
}
