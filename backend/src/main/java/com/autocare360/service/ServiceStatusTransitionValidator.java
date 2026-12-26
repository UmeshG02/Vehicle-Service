package com.autocare360.service;

import com.autocare360.enums.ServiceRequestStatus;
import com.autocare360.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static com.autocare360.enums.ServiceRequestStatus.*;

/**
 * Centralized state-transition validator enforcing strict AutoCare360 service lifecycle rules.
 * Arbitrary status jumps are rejected with 400 Bad Request.
 */
@Component
public class ServiceStatusTransitionValidator {

    private static final Map<ServiceRequestStatus, Set<ServiceRequestStatus>> ALLOWED = new EnumMap<>(ServiceRequestStatus.class);

    static {
        ALLOWED.put(CREATED, EnumSet.of(INSPECTION_IN_PROGRESS, ESTIMATE_PENDING, CANCELLED));
        ALLOWED.put(INSPECTION_IN_PROGRESS, EnumSet.of(ESTIMATE_PENDING, AWAITING_CUSTOMER_APPROVAL, CANCELLED));
        ALLOWED.put(ESTIMATE_PENDING, EnumSet.of(AWAITING_CUSTOMER_APPROVAL, CANCELLED));
        ALLOWED.put(AWAITING_CUSTOMER_APPROVAL, EnumSet.of(APPROVED, ESTIMATE_PENDING, CANCELLED));
        ALLOWED.put(APPROVED, EnumSet.of(ASSIGNED, ESTIMATE_PENDING, CANCELLED));
        ALLOWED.put(ASSIGNED, EnumSet.of(IN_PROGRESS, WAITING_FOR_PARTS, ESTIMATE_PENDING, CANCELLED));
        ALLOWED.put(IN_PROGRESS, EnumSet.of(WAITING_FOR_PARTS, SERVICE_COMPLETED, ESTIMATE_PENDING, CANCELLED));
        ALLOWED.put(WAITING_FOR_PARTS, EnumSet.of(IN_PROGRESS, ESTIMATE_PENDING, CANCELLED));
        ALLOWED.put(SERVICE_COMPLETED, EnumSet.of(QUALITY_CHECK));
        ALLOWED.put(QUALITY_CHECK, EnumSet.of(READY_FOR_DELIVERY, IN_PROGRESS));
        ALLOWED.put(READY_FOR_DELIVERY, EnumSet.of(DELIVERED));
        ALLOWED.put(DELIVERED, EnumSet.noneOf(ServiceRequestStatus.class));
        ALLOWED.put(CANCELLED, EnumSet.noneOf(ServiceRequestStatus.class));
    }

    public void validate(ServiceRequestStatus from, ServiceRequestStatus to) {
        if (from == to) {
            return;
        }
        if (from == DELIVERED) {
            throw new BadRequestException("Delivered service requests cannot be modified.");
        }
        if (from == CANCELLED) {
            throw new BadRequestException("Cancelled service requests cannot be transitioned.");
        }
        Set<ServiceRequestStatus> allowedTargets = ALLOWED.getOrDefault(from, EnumSet.noneOf(ServiceRequestStatus.class));
        if (!allowedTargets.contains(to)) {
            throw new BadRequestException(
                    "Invalid service status transition from " + from + " to " + to + ". Allowed next states: " + allowedTargets);
        }
    }

    public Set<ServiceRequestStatus> getAllowedNext(ServiceRequestStatus from) {
        return ALLOWED.getOrDefault(from, EnumSet.noneOf(ServiceRequestStatus.class));
    }
}
