package com.autocare360.repository;

import com.autocare360.entity.ServiceType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ServiceTypeRepository extends JpaRepository<ServiceType, Long> {
    List<ServiceType> findByActiveTrueOrderByNameAsc();
    List<ServiceType> findAllByOrderByNameAsc();
    Optional<ServiceType> findByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCase(String name);
}
