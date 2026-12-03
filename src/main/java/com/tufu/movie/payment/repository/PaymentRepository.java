package com.tufu.movie.payment.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tufu.movie.payment.entity.Payment;

import jakarta.persistence.LockModeType;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    /**
     * Row lock so a webhook retry and a concurrent delivery can't both credit
     * coins.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.reference = :reference")
    Optional<Payment> findByReferenceForUpdate(@Param("reference") String reference);

    @EntityGraph(attributePaths = "coinPackage")
    Optional<Payment> findByIdAndClient_Id(Long id, Long clientId);

    @EntityGraph(attributePaths = "coinPackage")
    Page<Payment> findByClient_IdOrderByCreatedAtDesc(Long clientId, Pageable pageable);

    @EntityGraph(attributePaths = { "coinPackage", "client" })
    @Query("select p from Payment p where (:status is null or p.status = :status)")
    Page<Payment> search(@Param("status") Payment.Status status, Pageable pageable);

    @EntityGraph(attributePaths = { "coinPackage", "client" })
    List<Payment> findTop5ByOrderByCreatedAtDesc();

    long countByStatus(Payment.Status status);

    @Query("select coalesce(sum(p.amountCents), 0) from Payment p where p.status = :status")
    long sumAmountByStatus(@Param("status") Payment.Status status);

    @Query("select coalesce(sum(p.coins), 0) from Payment p where p.status = :status")
    long sumCoinsByStatus(@Param("status") Payment.Status status);
}
