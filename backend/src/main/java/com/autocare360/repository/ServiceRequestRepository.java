package com.autocare360.repository;

import com.autocare360.entity.ServiceRequest;
import com.autocare360.enums.ServiceRequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, Long> {
    Optional<ServiceRequest> findByAppointmentId(Long appointmentId);
    Optional<ServiceRequest> findByRequestNumber(String requestNumber);
    boolean existsByVehicleId(Long vehicleId);
    long countByMechanicIdAndStatusIn(Long mechanicId, Collection<ServiceRequestStatus> statuses);
    long countByCustomerIdAndStatusIn(Long customerId, Collection<ServiceRequestStatus> statuses);
    long countByCustomerIdAndStatus(Long customerId, ServiceRequestStatus status);
    long countByStatusIn(Collection<ServiceRequestStatus> statuses);
    long countByStatus(ServiceRequestStatus status);
    List<ServiceRequest> findByVehicleIdOrderByCreatedAtDesc(Long vehicleId);
    List<ServiceRequest> findByMechanicIdOrderByCreatedAtDesc(Long mechanicId);
    List<ServiceRequest> findByStatusIn(Collection<ServiceRequestStatus> statuses);

    @Query("""
            SELECT sr FROM ServiceRequest sr
            JOIN FETCH sr.customer c
            JOIN FETCH sr.vehicle v
            JOIN FETCH sr.serviceType st
            LEFT JOIN FETCH sr.advisor adv
            LEFT JOIN FETCH sr.mechanic m
            WHERE (:customerId IS NULL OR c.id = :customerId)
              AND (:mechanicId IS NULL OR m.id = :mechanicId)
              AND (:status IS NULL OR sr.status = :status)
              AND (:search IS NULL OR LOWER(sr.requestNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(v.registrationNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<ServiceRequest> searchRequests(
            @Param("customerId") Long customerId,
            @Param("mechanicId") Long mechanicId,
            @Param("status") ServiceRequestStatus status,
            @Param("search") String search,
            Pageable pageable
    );
}
