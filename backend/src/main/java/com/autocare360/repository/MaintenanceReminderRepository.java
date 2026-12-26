package com.autocare360.repository;

import com.autocare360.entity.MaintenanceReminder;
import com.autocare360.enums.ReminderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface MaintenanceReminderRepository extends JpaRepository<MaintenanceReminder, Long> {
    boolean existsByVehicleIdAndReminderTypeAndDueDate(Long vehicleId, String reminderType, LocalDate dueDate);
    long countByCustomerIdAndStatusIn(Long customerId, Collection<ReminderStatus> statuses);
    List<MaintenanceReminder> findByStatusIn(Collection<ReminderStatus> statuses);

    @Query("""
            SELECT r FROM MaintenanceReminder r
            JOIN FETCH r.vehicle v
            JOIN FETCH r.customer c
            LEFT JOIN FETCH r.serviceType st
            WHERE (:customerId IS NULL OR c.id = :customerId)
              AND (:vehicleId IS NULL OR v.id = :vehicleId)
              AND (:status IS NULL OR r.status = :status)
            ORDER BY r.dueDate ASC
            """)
    List<MaintenanceReminder> findFiltered(
            @Param("customerId") Long customerId,
            @Param("vehicleId") Long vehicleId,
            @Param("status") ReminderStatus status
    );
}
