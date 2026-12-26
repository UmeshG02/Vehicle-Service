package com.autocare360;

import com.autocare360.enums.ServiceRequestStatus;
import com.autocare360.exception.BadRequestException;
import com.autocare360.service.ServiceStatusTransitionValidator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ServiceStatusTransitionValidatorTest {

    private final ServiceStatusTransitionValidator validator = new ServiceStatusTransitionValidator();

    @Test
    void allowsValidWorkflowTransitions() {
        assertDoesNotThrow(() -> validator.validate(ServiceRequestStatus.CREATED, ServiceRequestStatus.INSPECTION_IN_PROGRESS));
        assertDoesNotThrow(() -> validator.validate(ServiceRequestStatus.AWAITING_CUSTOMER_APPROVAL, ServiceRequestStatus.APPROVED));
        assertDoesNotThrow(() -> validator.validate(ServiceRequestStatus.APPROVED, ServiceRequestStatus.ASSIGNED));
        assertDoesNotThrow(() -> validator.validate(ServiceRequestStatus.ASSIGNED, ServiceRequestStatus.IN_PROGRESS));
        assertDoesNotThrow(() -> validator.validate(ServiceRequestStatus.IN_PROGRESS, ServiceRequestStatus.SERVICE_COMPLETED));
        assertDoesNotThrow(() -> validator.validate(ServiceRequestStatus.SERVICE_COMPLETED, ServiceRequestStatus.QUALITY_CHECK));
        assertDoesNotThrow(() -> validator.validate(ServiceRequestStatus.QUALITY_CHECK, ServiceRequestStatus.READY_FOR_DELIVERY));
        assertDoesNotThrow(() -> validator.validate(ServiceRequestStatus.READY_FOR_DELIVERY, ServiceRequestStatus.DELIVERED));
    }

    @Test
    void rejectsInvalidTransitionsAndDeliveredModifications() {
        assertThrows(BadRequestException.class,
                () -> validator.validate(ServiceRequestStatus.CREATED, ServiceRequestStatus.DELIVERED));
        assertThrows(BadRequestException.class,
                () -> validator.validate(ServiceRequestStatus.CREATED, ServiceRequestStatus.IN_PROGRESS));
        assertThrows(BadRequestException.class,
                () -> validator.validate(ServiceRequestStatus.AWAITING_CUSTOMER_APPROVAL, ServiceRequestStatus.IN_PROGRESS));
        assertThrows(BadRequestException.class,
                () -> validator.validate(ServiceRequestStatus.DELIVERED, ServiceRequestStatus.IN_PROGRESS));
        assertThrows(BadRequestException.class,
                () -> validator.validate(ServiceRequestStatus.CANCELLED, ServiceRequestStatus.APPROVED));
    }
}
