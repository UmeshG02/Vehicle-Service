package com.autocare360.repository;

import com.autocare360.entity.MechanicProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MechanicProfileRepository extends JpaRepository<MechanicProfile, Long> {
    Optional<MechanicProfile> findByUserId(Long userId);
    boolean existsByEmployeeId(String employeeId);
    List<MechanicProfile> findByAvailableTrue();
    long countByAvailableTrue();
}
