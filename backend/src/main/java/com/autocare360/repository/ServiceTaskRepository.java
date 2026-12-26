package com.autocare360.repository;

import com.autocare360.entity.ServiceTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServiceTaskRepository extends JpaRepository<ServiceTask, Long> {
    List<ServiceTask> findByServiceRequestIdOrderBySortOrderAscIdAsc(Long serviceRequestId);
    long countByServiceRequestIdAndMandatoryTrueAndCompletedFalse(Long serviceRequestId);
}
