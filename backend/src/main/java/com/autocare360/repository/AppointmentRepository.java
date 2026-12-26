package com.autocare360.repository;

import com.autocare360.entity.Appointment;
import com.autocare360.enums.AppointmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    boolean existsByVehicleId(Long vehicleId);
    boolean existsByVehicleIdAndStatusIn(Long vehicleId, Collection<AppointmentStatus> statuses);
    long countByCustomerIdAndStatusIn(Long customerId, Collection<AppointmentStatus> statuses);
    long countByAppointmentDate(LocalDate date);
    long countByAppointmentDateAndStatusNotIn(LocalDate date, Collection<AppointmentStatus> excluded);
    List<Appointment> findByAppointmentDateBetween(LocalDate from, LocalDate to);
    boolean existsByBookingReference(String ref);

    @Query("""
            SELECT a FROM Appointment a
            JOIN FETCH a.customer c
            JOIN FETCH a.vehicle v
            JOIN FETCH a.serviceType st
            WHERE (:customerId IS NULL OR c.id = :customerId)
              AND (:status IS NULL OR a.status = :status)
              AND (:date IS NULL OR a.appointmentDate = :date)
              AND (:search IS NULL OR LOWER(a.bookingReference) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(v.registrationNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Appointment> searchAppointments(
            @Param("customerId") Long customerId,
            @Param("status") AppointmentStatus status,
            @Param("date") LocalDate date,
            @Param("search") String search,
            Pageable pageable
    );
}
