package com.autocare360.service;

import com.autocare360.config.AppProperties;
import com.autocare360.dto.PageResponse;
import com.autocare360.dto.ServiceDtos.*;
import com.autocare360.entity.*;
import com.autocare360.enums.*;
import com.autocare360.exception.BadRequestException;
import com.autocare360.exception.ConflictException;
import com.autocare360.exception.ForbiddenException;
import com.autocare360.exception.ResourceNotFoundException;
import com.autocare360.repository.*;
import com.autocare360.security.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Service
public class ServiceRequestService {

    public static final Set<ServiceRequestStatus> ACTIVE_JOB_STATUSES = EnumSet.of(
            ServiceRequestStatus.ASSIGNED,
            ServiceRequestStatus.IN_PROGRESS,
            ServiceRequestStatus.WAITING_FOR_PARTS
    );

    private final ServiceRequestRepository srRepository;
    private final AppointmentRepository appointmentRepository;
    private final VehicleRepository vehicleRepository;
    private final ServiceTypeRepository serviceTypeRepository;
    private final UserRepository userRepository;
    private final MechanicProfileRepository mechanicProfileRepository;
    private final ServiceTaskRepository taskRepository;
    private final ServiceStatusHistoryRepository historyRepository;
    private final InvoiceRepository invoiceRepository;
    private final FeedbackRepository feedbackRepository;
    private final MaintenanceReminderRepository reminderRepository;
    private final ServiceStatusTransitionValidator transitionValidator;
    private final NotificationService notificationService;
    private final RealtimeEventPublisher realtimePublisher;
    private final AuditService auditService;
    private final DtoMapper mapper;
    private final AppProperties properties;

    public ServiceRequestService(
            ServiceRequestRepository srRepository,
            AppointmentRepository appointmentRepository,
            VehicleRepository vehicleRepository,
            ServiceTypeRepository serviceTypeRepository,
            UserRepository userRepository,
            MechanicProfileRepository mechanicProfileRepository,
            ServiceTaskRepository taskRepository,
            ServiceStatusHistoryRepository historyRepository,
            InvoiceRepository invoiceRepository,
            FeedbackRepository feedbackRepository,
            MaintenanceReminderRepository reminderRepository,
            ServiceStatusTransitionValidator transitionValidator,
            NotificationService notificationService,
            RealtimeEventPublisher realtimePublisher,
            AuditService auditService,
            DtoMapper mapper,
            AppProperties properties
    ) {
        this.srRepository = srRepository;
        this.appointmentRepository = appointmentRepository;
        this.vehicleRepository = vehicleRepository;
        this.serviceTypeRepository = serviceTypeRepository;
        this.userRepository = userRepository;
        this.mechanicProfileRepository = mechanicProfileRepository;
        this.taskRepository = taskRepository;
        this.historyRepository = historyRepository;
        this.invoiceRepository = invoiceRepository;
        this.feedbackRepository = feedbackRepository;
        this.reminderRepository = reminderRepository;
        this.transitionValidator = transitionValidator;
        this.notificationService = notificationService;
        this.realtimePublisher = realtimePublisher;
        this.auditService = auditService;
        this.mapper = mapper;
        this.properties = properties;
    }

    @Transactional
    public ServiceRequestResponse createServiceRequest(CustomUserDetails advisorUser, CreateServiceRequestPayload req) {
        User advisor = userRepository.findById(advisorUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Advisor not found."));

        Appointment appointment = null;
        Vehicle vehicle;
        ServiceType serviceType;
        int mileage;
        String complaints = req.customerComplaints();

        if (req.appointmentId() != null) {
            appointment = appointmentRepository.findById(req.appointmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Appointment not found."));
            if (srRepository.findByAppointmentId(appointment.getId()).isPresent()) {
                throw new ConflictException("A service request already exists for this appointment.");
            }
            if (appointment.getStatus() != AppointmentStatus.CHECKED_IN) {
                throw new BadRequestException("Appointment must be CHECKED_IN before creating a service request.");
            }
            vehicle = appointment.getVehicle();
            serviceType = appointment.getServiceType();
            mileage = req.currentMileage() != null ? req.currentMileage()
                    : (appointment.getCheckInMileage() != null ? appointment.getCheckInMileage() : vehicle.getOdometerReading());
            if (complaints == null || complaints.isBlank()) {
                complaints = appointment.getIssueDescription();
            }
        } else {
            if (req.vehicleId() == null || req.serviceTypeId() == null) {
                throw new BadRequestException("Either appointmentId or both vehicleId and serviceTypeId are required.");
            }
            vehicle = vehicleRepository.findById(req.vehicleId())
                    .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found."));
            serviceType = serviceTypeRepository.findById(req.serviceTypeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Service type not found."));
            mileage = req.currentMileage() != null ? req.currentMileage() : vehicle.getOdometerReading();
        }

        if (mileage > vehicle.getOdometerReading()) {
            vehicle.setOdometerReading(mileage);
            vehicleRepository.save(vehicle);
        }

        ServiceRequest sr = new ServiceRequest();
        sr.setRequestNumber(generateRequestNumber());
        sr.setAppointment(appointment);
        sr.setCustomer(vehicle.getOwner());
        sr.setVehicle(vehicle);
        sr.setServiceType(serviceType);
        sr.setAdvisor(advisor);
        sr.setStatus(ServiceRequestStatus.CREATED);
        sr.setPriority(req.priority() != null ? req.priority() : ServicePriority.NORMAL);
        sr.setCurrentMileage(mileage);
        sr.setCustomerComplaints(complaints);
        sr.setInspectionFindings(req.inspectionFindings());
        sr.setEstimatedCompletionTime(req.estimatedCompletionTime());
        sr.setApprovalStatus(ApprovalStatus.PENDING);
        sr = srRepository.save(sr);

        // Create default starter checklist task
        ServiceTask task = new ServiceTask();
        task.setServiceRequest(sr);
        task.setTitle("Initial Vehicle Inspection & " + serviceType.getName());
        task.setDescription("Perform standard diagnostic checks and complete requested service.");
        task.setMandatory(true);
        task.setSortOrder(1);
        taskRepository.save(task);

        recordHistoryAndBroadcast(sr, null, ServiceRequestStatus.CREATED, advisor,
                "Service request created from check-in.");
        auditService.log(advisor.getId(), advisor.getEmail(), "SERVICE_REQUEST_CREATED",
                "SERVICE_REQUEST", sr.getId(), "Created " + sr.getRequestNumber());
        return buildResponse(sr);
    }

    @Transactional(readOnly = true)
    public PageResponse<ServiceRequestResponse> listRequests(CustomUserDetails user, ServiceRequestStatus status,
                                                             String search, Pageable pageable) {
        Long customerFilter = user.getRole() == Role.CUSTOMER ? user.getId() : null;
        Long mechanicFilter = user.getRole() == Role.MECHANIC ? user.getId() : null;
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<ServiceRequest> page = srRepository.searchRequests(customerFilter, mechanicFilter, status, cleanSearch, pageable);
        return PageResponse.from(page.map(this::buildResponse));
    }

    @Transactional(readOnly = true)
    public ServiceRequestResponse getRequest(CustomUserDetails user, Long id) {
        ServiceRequest sr = findAndAuthorize(user, id);
        return buildResponse(sr);
    }

    @Transactional
    public ServiceRequestResponse assignMechanic(CustomUserDetails actor, Long srId, AssignMechanicRequest req) {
        ServiceRequest sr = findOrThrow(srId);
        if (sr.getStatus() == ServiceRequestStatus.DELIVERED || sr.getStatus() == ServiceRequestStatus.CANCELLED) {
            throw new BadRequestException("Cannot assign a mechanic to a closed service request.");
        }
        if (sr.getApprovalStatus() != ApprovalStatus.APPROVED && sr.getApprovalStatus() != ApprovalStatus.NOT_REQUIRED) {
            throw new BadRequestException("Customer must approve the cost estimate before assigning a mechanic.");
        }

        User mechanic = userRepository.findById(req.mechanicId())
                .orElseThrow(() -> new ResourceNotFoundException("Mechanic user not found."));
        if (mechanic.getRole() != Role.MECHANIC || !mechanic.isActive()) {
            throw new BadRequestException("Selected user is not an active mechanic.");
        }
        MechanicProfile profile = mechanicProfileRepository.findByUserId(mechanic.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Mechanic profile not found."));
        if (!profile.isAvailable()) {
            throw new BadRequestException("Selected mechanic is currently marked unavailable.");
        }
        long currentActive = srRepository.countByMechanicIdAndStatusIn(mechanic.getId(), ACTIVE_JOB_STATUSES);
        if (sr.getMechanic() == null || !sr.getMechanic().getId().equals(mechanic.getId())) {
            if (currentActive >= profile.getMaxActiveJobs()) {
                throw new ConflictException("Mechanic " + mechanic.getFullName()
                        + " has reached maximum active job capacity (" + profile.getMaxActiveJobs() + ").");
            }
        }

        ServiceRequestStatus prev = sr.getStatus();
        sr.setMechanic(mechanic);
        if (prev == ServiceRequestStatus.APPROVED) {
            transitionValidator.validate(prev, ServiceRequestStatus.ASSIGNED);
            sr.setStatus(ServiceRequestStatus.ASSIGNED);
        }
        sr = srRepository.save(sr);

        User actorEntity = userRepository.getReferenceById(actor.getId());
        recordHistoryAndBroadcast(sr, prev, sr.getStatus(), actorEntity,
                "Assigned to mechanic " + mechanic.getFullName() + (req.remarks() != null ? " — " + req.remarks() : ""));
        notificationService.notifyUser(mechanic, "JOB_ASSIGNED",
                "New Job Assigned: " + sr.getRequestNumber(),
                sr.getVehicle().getRegistrationNumber() + " (" + sr.getServiceType().getName() + ") assigned to you.",
                "SERVICE_REQUEST", sr.getId(), "/mechanic/assigned");
        notificationService.notifyUser(sr.getCustomer(), "MECHANIC_ASSIGNED",
                "Mechanic Assigned",
                mechanic.getFullName() + " has been assigned to your service " + sr.getRequestNumber() + ".",
                "SERVICE_REQUEST", sr.getId(), "/customer/track/" + sr.getId());
        auditService.log(actor.getId(), actor.getEmail(), "MECHANIC_ASSIGNED", "SERVICE_REQUEST", sr.getId(),
                "Assigned mechanic " + mechanic.getEmail() + " to " + sr.getRequestNumber());
        return buildResponse(sr);
    }

    @Transactional
    public ServiceRequestResponse updateStatus(CustomUserDetails actor, Long srId, UpdateServiceStatusRequest req) {
        ServiceRequest sr = findAndAuthorize(actor, srId);
        if (actor.getRole() == Role.CUSTOMER) {
            throw new ForbiddenException("Customers cannot directly change service workflow status.");
        }

        ServiceRequestStatus from = sr.getStatus();
        ServiceRequestStatus to = req.status();
        transitionValidator.validate(from, to);

        // Role-specific & business guards
        if (to == ServiceRequestStatus.IN_PROGRESS) {
            if (sr.getApprovalStatus() != ApprovalStatus.APPROVED && sr.getApprovalStatus() != ApprovalStatus.NOT_REQUIRED) {
                throw new BadRequestException("Cannot start unapproved service work. Customer estimate approval is required.");
            }
            if (actor.getRole() == Role.MECHANIC && (sr.getMechanic() == null || !sr.getMechanic().getId().equals(actor.getId()))) {
                throw new ForbiddenException("Only the assigned mechanic can start this job.");
            }
            if (sr.getActualStartTime() == null) {
                sr.setActualStartTime(Instant.now());
            }
        }

        if (to == ServiceRequestStatus.SERVICE_COMPLETED) {
            long unfinishedMandatory = taskRepository.countByServiceRequestIdAndMandatoryTrueAndCompletedFalse(sr.getId());
            if (unfinishedMandatory > 0) {
                throw new BadRequestException("Cannot mark service completed while " + unfinishedMandatory
                        + " mandatory checklist task(s) remain unfinished.");
            }
            sr.setActualCompletionTime(Instant.now());
        }

        if (to == ServiceRequestStatus.QUALITY_CHECK && actor.getRole() != Role.SERVICE_ADVISOR && actor.getRole() != Role.ADMIN && actor.getRole() != Role.MECHANIC) {
            throw new ForbiddenException("Unauthorized to submit for quality check.");
        }

        if (to == ServiceRequestStatus.READY_FOR_DELIVERY) {
            if (actor.getRole() == Role.MECHANIC) {
                throw new ForbiddenException("Only a service advisor or admin can approve quality check.");
            }
            if (!Boolean.TRUE.equals(sr.getQualityCheckPassed())) {
                throw new BadRequestException("Quality inspection must pass before marking Ready for Delivery.");
            }
        }

        if (to == ServiceRequestStatus.DELIVERED) {
            if (actor.getRole() == Role.MECHANIC) {
                throw new ForbiddenException("Only a service advisor or admin can mark a vehicle as delivered.");
            }
            Invoice inv = invoiceRepository.findByServiceRequestId(sr.getId())
                    .orElseThrow(() -> new BadRequestException("A finalized invoice must be generated before delivery."));
            if (properties.getBilling().isRequireFullPaymentForDelivery() && inv.getPaymentStatus() != PaymentStatus.PAID) {
                throw new BadRequestException("Outstanding balance of " + inv.getOutstandingAmount()
                        + " must be settled before vehicle delivery.");
            }
            sr.setDeliveredAt(Instant.now());
            Vehicle v = sr.getVehicle();
            v.setLastServiceDate(LocalDate.now());
            LocalDate nextDate = LocalDate.now().plusDays(sr.getServiceType().getDefaultIntervalDays());
            int nextOdo = sr.getCurrentMileage() + sr.getServiceType().getDefaultIntervalKm();
            sr.setNextServiceDate(nextDate);
            sr.setNextServiceOdometer(nextOdo);
            vehicleRepository.save(v);
            createPostDeliveryReminder(sr, nextDate, nextOdo);
        }

        if (req.technicalFindings() != null) sr.setTechnicalFindings(req.technicalFindings());
        if (req.finalServiceNotes() != null) sr.setFinalServiceNotes(req.finalServiceNotes());
        if (req.inspectionFindings() != null) sr.setInspectionFindings(req.inspectionFindings());

        sr.setStatus(to);
        sr = srRepository.save(sr);

        User actorEntity = userRepository.getReferenceById(actor.getId());
        recordHistoryAndBroadcast(sr, from, to, actorEntity, req.remarks());

        String eventType = to == ServiceRequestStatus.SERVICE_COMPLETED ? "SERVICE_COMPLETED"
                : to == ServiceRequestStatus.READY_FOR_DELIVERY ? "READY_FOR_DELIVERY"
                : to == ServiceRequestStatus.IN_PROGRESS ? "SERVICE_STARTED" : "SERVICE_STATUS_UPDATED";

        notificationService.notifyUser(sr.getCustomer(), eventType,
                "Service Update: " + to.name().replace('_', ' '),
                sr.getRequestNumber() + " (" + sr.getVehicle().getRegistrationNumber() + ") is now "
                        + to.name().replace('_', ' ') + ".",
                "SERVICE_REQUEST", sr.getId(), "/customer/track/" + sr.getId());

        auditService.log(actor.getId(), actor.getEmail(), "SERVICE_STATUS_CHANGED", "SERVICE_REQUEST", sr.getId(),
                sr.getRequestNumber() + ": " + from + " -> " + to);

        return buildResponse(sr);
    }

    @Transactional
    public ServiceRequestResponse performQualityCheck(CustomUserDetails actor, Long srId, QualityCheckRequest req) {
        ServiceRequest sr = findOrThrow(srId);
        if (sr.getStatus() != ServiceRequestStatus.QUALITY_CHECK && sr.getStatus() != ServiceRequestStatus.SERVICE_COMPLETED) {
            throw new BadRequestException("Service request must be in SERVICE_COMPLETED or QUALITY_CHECK stage.");
        }
        User actorEntity = userRepository.getReferenceById(actor.getId());
        ServiceRequestStatus from = sr.getStatus();
        sr.setQualityCheckPassed(req.passed());
        sr.setQualityCheckNotes(req.notes());
        sr.setQualityCheckedBy(actorEntity);
        sr.setQualityCheckedAt(Instant.now());

        ServiceRequestStatus target = req.passed() ? ServiceRequestStatus.READY_FOR_DELIVERY : ServiceRequestStatus.IN_PROGRESS;
        if (from == ServiceRequestStatus.SERVICE_COMPLETED && req.passed()) {
            sr.setStatus(ServiceRequestStatus.QUALITY_CHECK);
            srRepository.save(sr);
            recordHistoryAndBroadcast(sr, from, ServiceRequestStatus.QUALITY_CHECK, actorEntity,
                    "Quality inspection started.");
            from = ServiceRequestStatus.QUALITY_CHECK;
        }
        sr.setStatus(target);
        sr = srRepository.save(sr);

        recordHistoryAndBroadcast(sr, from, target, actorEntity,
                (req.passed() ? "QC PASSED: " : "QC FAILED (rework needed): ") + (req.notes() != null ? req.notes() : ""));

        notificationService.notifyUser(sr.getCustomer(),
                req.passed() ? "READY_FOR_DELIVERY" : "SERVICE_STATUS_UPDATED",
                req.passed() ? "Quality Check Passed" : "Additional Service Check",
                sr.getRequestNumber() + (req.passed()
                        ? " passed quality inspection and is ready for billing & delivery."
                        : " is undergoing an additional workshop check."),
                "SERVICE_REQUEST", sr.getId(), "/customer/track/" + sr.getId());
        return buildResponse(sr);
    }

    @Transactional
    public ServiceTaskResponse addTask(CustomUserDetails actor, Long srId, CreateTaskRequest req) {
        ServiceRequest sr = findAndAuthorize(actor, srId);
        if (sr.getStatus() == ServiceRequestStatus.DELIVERED) {
            throw new BadRequestException("Cannot add tasks to a delivered service request.");
        }
        List<ServiceTask> existing = taskRepository.findByServiceRequestIdOrderBySortOrderAscIdAsc(srId);
        ServiceTask task = new ServiceTask();
        task.setServiceRequest(sr);
        task.setTitle(req.title().trim());
        task.setDescription(req.description());
        task.setMandatory(req.mandatory());
        task.setSortOrder(existing.size() + 1);
        return mapper.toTaskResponse(taskRepository.save(task));
    }

    @Transactional
    public ServiceTaskResponse updateTask(CustomUserDetails actor, Long srId, Long taskId, UpdateTaskRequest req) {
        ServiceRequest sr = findAndAuthorize(actor, srId);
        if (actor.getRole() == Role.CUSTOMER) {
            throw new ForbiddenException("Customers cannot modify service checklist tasks.");
        }
        if (sr.getStatus() == ServiceRequestStatus.DELIVERED) {
            throw new BadRequestException("Cannot modify tasks on a delivered service request.");
        }
        ServiceTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Service task not found."));
        if (!task.getServiceRequest().getId().equals(srId)) {
            throw new BadRequestException("Task does not belong to the specified service request.");
        }
        if (req.completed() != null) {
            task.setCompleted(req.completed());
            if (req.completed()) {
                task.setCompletedBy(userRepository.getReferenceById(actor.getId()));
                task.setCompletedAt(Instant.now());
            } else {
                task.setCompletedBy(null);
                task.setCompletedAt(null);
            }
        }
        if (req.notes() != null) {
            task.setNotes(req.notes());
        }
        return mapper.toTaskResponse(taskRepository.save(task));
    }

    @Transactional(readOnly = true)
    public List<StatusHistoryResponse> getTimeline(CustomUserDetails user, Long srId) {
        findAndAuthorize(user, srId);
        return historyRepository.findByServiceRequestIdOrderByCreatedAtAscIdAsc(srId).stream()
                .map(mapper::toStatusHistoryResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ServiceRequestResponse> getMechanicJobs(CustomUserDetails mechanic) {
        return srRepository.findByMechanicIdOrderByCreatedAtDesc(mechanic.getId()).stream()
                .map(this::buildResponse).toList();
    }

    public ServiceRequest findOrThrow(Long id) {
        return srRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service request not found."));
    }

    public ServiceRequest findAndAuthorize(CustomUserDetails user, Long id) {
        ServiceRequest sr = findOrThrow(id);
        if (user.getRole() == Role.CUSTOMER && !sr.getCustomer().getId().equals(user.getId())) {
            throw new ForbiddenException("You are not authorized to access this service request.");
        }
        if (user.getRole() == Role.MECHANIC && (sr.getMechanic() == null || !sr.getMechanic().getId().equals(user.getId()))) {
            throw new ForbiddenException("You can only access service jobs assigned to you.");
        }
        return sr;
    }

    public ServiceRequestResponse buildResponse(ServiceRequest sr) {
        Invoice inv = invoiceRepository.findByServiceRequestId(sr.getId()).orElse(null);
        boolean hasFeedback = feedbackRepository.existsByServiceRequestId(sr.getId());
        List<ServiceTask> tasks = taskRepository.findByServiceRequestIdOrderBySortOrderAscIdAsc(sr.getId());
        return mapper.toServiceRequestResponse(
                sr, inv != null ? inv.getId() : null,
                inv != null ? inv.getPaymentStatus() : null, hasFeedback, tasks);
    }

    public void recordHistoryAndBroadcast(ServiceRequest sr, ServiceRequestStatus from,
                                          ServiceRequestStatus to, User actor, String remarks) {
        ServiceStatusHistory h = new ServiceStatusHistory();
        h.setServiceRequest(sr);
        h.setPreviousStatus(from);
        h.setNewStatus(to);
        h.setUpdatedBy(actor);
        h.setRemarks(remarks);
        historyRepository.save(h);

        realtimePublisher.publishStatusUpdate(new LiveStatusEvent(
                sr.getId(), sr.getRequestNumber(), from, to,
                actor.getFullName(), remarks, Instant.now()));
    }

    private void createPostDeliveryReminder(ServiceRequest sr, LocalDate nextDate, int nextOdo) {
        String reminderType = sr.getServiceType().getName();
        if (reminderRepository.existsByVehicleIdAndReminderTypeAndDueDate(sr.getVehicle().getId(), reminderType, nextDate)) {
            return;
        }
        MaintenanceReminder r = new MaintenanceReminder();
        r.setVehicle(sr.getVehicle());
        r.setCustomer(sr.getCustomer());
        r.setServiceType(sr.getServiceType());
        r.setReminderType(reminderType);
        r.setDueDate(nextDate);
        r.setDueOdometer(nextOdo);
        r.setStatus(ReminderStatus.UPCOMING);
        r.setSourceServiceRequest(sr);
        r.setNotes("Auto-generated after completed service " + sr.getRequestNumber());
        reminderRepository.save(r);
    }

    private String generateRequestNumber() {
        int year = LocalDate.now().getYear();
        String candidate = "SR-" + year + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        while (srRepository.findByRequestNumber(candidate).isPresent()) {
            candidate = "SR-" + year + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        }
        return candidate;
    }
}
