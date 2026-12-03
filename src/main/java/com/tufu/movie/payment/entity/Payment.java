package com.tufu.movie.payment.entity;

import java.time.Instant;

import com.tufu.movie.client.entity.Client;
import com.tufu.movie.wallet.entity.CoinPackage;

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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * A coin-pack purchase with real money. Coins are credited only when the
 * payment
 * provider confirms it (webhook), never on the app's word.
 */
@Entity
@Table(name = "payments", indexes = {
        @Index(name = "idx_payments_client", columnList = "client_id, created_at"),
        @Index(name = "idx_payments_status", columnList = "status")
})
@Getter
@Setter
public class Payment {

    public enum Status {
        PENDING,
        PAID,
        FAILED,
        CANCELLED
    }

    public enum Method {
        ABA_PAY,
        CARD,
        KHQR
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Our id sent to the provider and echoed back in its webhook. */
    @Column(nullable = false, unique = true, length = 40)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "coin_package_id", nullable = false)
    private CoinPackage coinPackage;

    /**
     * Coins to credit, copied from the package at checkout so later edits don't
     * change it.
     */
    @Column(nullable = false)
    private int coins;

    @Column(name = "amount_cents", nullable = false)
    private long amountCents;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Method method;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Status status = Status.PENDING;

    @Column(name = "provider_transaction_id", length = 120)
    private String providerTransactionId;

    @Column(name = "failure_reason", length = 255)
    private String failureReason;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
