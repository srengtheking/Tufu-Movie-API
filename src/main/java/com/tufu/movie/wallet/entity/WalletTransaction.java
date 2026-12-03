package com.tufu.movie.wallet.entity;

import java.time.Instant;

import com.tufu.movie.client.entity.Client;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Append-only coin ledger. The client's {@code coinBalance} always equals the sum of
 * their transactions; {@code balanceAfter} records it at each step for auditing.
 */
@Entity
@Table(name = "wallet_transactions", indexes = @Index(name = "idx_wallet_tx_client", columnList = "client_id, created_at"))
@Getter
@Setter
public class WalletTransaction {

    public enum Type {
        TOP_UP,
        PURCHASE,
        ADJUSTMENT
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Type type;

    /** Positive = coins added, negative = coins spent. */
    @Column(nullable = false)
    private long amount;

    @Column(name = "balance_after", nullable = false)
    private long balanceAfter;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(name = "payment_id")
    private Long paymentId;

    @Column(name = "purchase_id")
    private Long purchaseId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
