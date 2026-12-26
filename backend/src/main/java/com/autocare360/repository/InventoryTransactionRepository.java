package com.autocare360.repository;

import com.autocare360.entity.InventoryTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {
    Page<InventoryTransaction> findBySparePartIdOrderByCreatedAtDesc(Long sparePartId, Pageable pageable);
    List<InventoryTransaction> findTop50ByOrderByCreatedAtDesc();
}
