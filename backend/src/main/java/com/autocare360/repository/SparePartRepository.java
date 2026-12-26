package com.autocare360.repository;

import com.autocare360.entity.SparePart;
import com.autocare360.enums.PartCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SparePartRepository extends JpaRepository<SparePart, Long> {
    Optional<SparePart> findBySkuIgnoreCase(String sku);
    boolean existsBySkuIgnoreCase(String sku);

    @Query("SELECT p FROM SparePart p WHERE p.active = true AND p.availableQuantity <= p.reorderLevel ORDER BY p.availableQuantity ASC")
    List<SparePart> findLowStockParts();

    @Query("SELECT COUNT(p) FROM SparePart p WHERE p.active = true AND p.availableQuantity <= p.reorderLevel")
    long countLowStockParts();

    @Query("""
            SELECT p FROM SparePart p LEFT JOIN FETCH p.supplier s
            WHERE (:category IS NULL OR p.category = :category)
              AND (:lowStockOnly = false OR p.availableQuantity <= p.reorderLevel)
              AND (:search IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(p.manufacturer, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<SparePart> searchParts(
            @Param("category") PartCategory category,
            @Param("lowStockOnly") boolean lowStockOnly,
            @Param("search") String search,
            Pageable pageable
    );
}
