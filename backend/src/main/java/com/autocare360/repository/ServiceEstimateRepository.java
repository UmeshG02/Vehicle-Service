package com.autocare360.repository;

import com.autocare360.entity.ServiceEstimate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ServiceEstimateRepository extends JpaRepository<ServiceEstimate, Long> {
    List<ServiceEstimate> findByServiceRequestIdOrderByRevisionNumberDesc(Long serviceRequestId);
    Optional<ServiceEstimate> findTopByServiceRequestIdOrderByRevisionNumberDesc(Long serviceRequestId);

    @Query("SELECT COALESCE(MAX(e.revisionNumber), 0) FROM ServiceEstimate e WHERE e.serviceRequest.id = :srId")
    int findMaxRevision(@Param("srId") Long srId);
}
