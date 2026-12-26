package com.autocare360.repository;

import com.autocare360.entity.ServiceStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServiceStatusHistoryRepository extends JpaRepository<ServiceStatusHistory, Long> {
    List<ServiceStatusHistory> findByServiceRequestIdOrderByCreatedAtAscIdAsc(Long serviceRequestId);
}
