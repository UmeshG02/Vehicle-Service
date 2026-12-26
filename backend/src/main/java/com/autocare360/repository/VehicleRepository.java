package com.autocare360.repository;

import com.autocare360.entity.Vehicle;
import com.autocare360.enums.VehicleType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
    Optional<Vehicle> findByRegistrationNumber(String registrationNumber);
    boolean existsByRegistrationNumber(String registrationNumber);
    long countByOwnerIdAndArchivedFalse(Long ownerId);
    long countByArchivedFalse();

    @Query("""
            SELECT v FROM Vehicle v JOIN FETCH v.owner o
            WHERE (:ownerId IS NULL OR o.id = :ownerId)
              AND (:includeArchived = true OR v.archived = false)
              AND (:vehicleType IS NULL OR v.vehicleType = :vehicleType)
              AND (:search IS NULL OR LOWER(v.registrationNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(v.manufacturer) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(v.model) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(o.fullName) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Vehicle> searchVehicles(
            @Param("ownerId") Long ownerId,
            @Param("includeArchived") boolean includeArchived,
            @Param("vehicleType") VehicleType vehicleType,
            @Param("search") String search,
            Pageable pageable
    );
}
