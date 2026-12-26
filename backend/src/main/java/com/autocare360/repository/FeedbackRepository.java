package com.autocare360.repository;

import com.autocare360.entity.Feedback;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    Optional<Feedback> findByServiceRequestId(Long serviceRequestId);
    boolean existsByServiceRequestId(Long serviceRequestId);
    List<Feedback> findAllByOrderByCreatedAtDesc();

    @Query("SELECT COALESCE(AVG(f.overallRating), 0) FROM Feedback f")
    Double findAverageRating();

    @Query("""
            SELECT f FROM Feedback f
            JOIN FETCH f.customer c
            JOIN FETCH f.serviceRequest sr
            JOIN FETCH sr.vehicle v
            WHERE (:customerId IS NULL OR c.id = :customerId)
              AND (:minRating IS NULL OR f.overallRating >= :minRating)
            ORDER BY f.createdAt DESC
            """)
    Page<Feedback> findFiltered(
            @Param("customerId") Long customerId,
            @Param("minRating") Integer minRating,
            Pageable pageable
    );
}
