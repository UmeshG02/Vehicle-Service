package com.autocare360.repository;

import com.autocare360.entity.JobCard;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface JobCardRepository extends JpaRepository<JobCard, Long> {
    Optional<JobCard> findByServiceRequestId(Long serviceRequestId);
}
