package com.autocare360.repository;

import com.autocare360.entity.Invoice;
import com.autocare360.enums.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findByServiceRequestId(Long serviceRequestId);
    boolean existsByServiceRequestId(Long serviceRequestId);
    long countByCustomerIdAndPaymentStatusIn(Long customerId, Collection<PaymentStatus> statuses);

    @Query("SELECT COALESCE(SUM(i.outstandingAmount), 0) FROM Invoice i WHERE i.paymentStatus IN ('UNPAID', 'PARTIALLY_PAID')")
    BigDecimal sumOutstandingAmount();

    @Query("""
            SELECT i FROM Invoice i
            JOIN FETCH i.customer c
            JOIN FETCH i.vehicle v
            JOIN FETCH i.serviceRequest sr
            WHERE (:customerId IS NULL OR c.id = :customerId)
              AND (:status IS NULL OR i.paymentStatus = :status)
              AND (:search IS NULL OR LOWER(i.invoiceNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(sr.requestNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(v.registrationNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Invoice> searchInvoices(
            @Param("customerId") Long customerId,
            @Param("status") PaymentStatus status,
            @Param("search") String search,
            Pageable pageable
    );
}
