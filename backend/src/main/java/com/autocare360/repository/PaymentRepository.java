package com.autocare360.repository;

import com.autocare360.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByInvoiceIdOrderByPaidAtDesc(Long invoiceId);
    Optional<Payment> findByIdempotencyKey(String idempotencyKey);
    List<Payment> findByPaidAtBetweenAndStatusOrderByPaidAtAsc(Instant from, Instant to, String status);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.status = 'COMPLETED' AND p.paidAt >= :from AND p.paidAt <= :to")
    BigDecimal sumCompletedRevenueBetween(@Param("from") Instant from, @Param("to") Instant to);
}
