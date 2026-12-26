package com.autocare360.repository;

import com.autocare360.entity.PartsUsage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface PartsUsageRepository extends JpaRepository<PartsUsage, Long> {
    List<PartsUsage> findByServiceRequestIdOrderByCreatedAtAsc(Long serviceRequestId);
    Optional<PartsUsage> findByIdempotencyKey(String idempotencyKey);

    @Query("""
            SELECT u.sparePart.id, u.sparePart.sku, u.sparePart.name, SUM(u.quantity - u.returnedQuantity)
            FROM PartsUsage u
            WHERE u.status <> com.autocare360.enums.PartUsageStatus.RETURNED
            GROUP BY u.sparePart.id, u.sparePart.sku, u.sparePart.name
            ORDER BY SUM(u.quantity - u.returnedQuantity) DESC
            """)
    List<Object[]> findMostConsumedParts();
}
