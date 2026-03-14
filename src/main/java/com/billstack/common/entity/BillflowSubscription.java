package com.billstack.common.entity;


import com.billstack.common.enums.Billflowsubscriptionstatus;
import com.billstack.common.enums.Billingfrequency;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


@Entity
@Table(name = "billflow_subscriptions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BillflowSubscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ── Relationships ─────────────────────────────────
    // @OneToOne because one business has exactly one BillFlow subscription
    // @JoinColumn = FK column in THIS table
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "business_id", nullable = false, unique = true)
    private Business business;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "billflow_plan_id")
    private BillflowPlan billflowPlan;

    // ── State Machine Status ──────────────────────────
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private Billflowsubscriptionstatus status = Billflowsubscriptionstatus.TRIAL;

    // ── Trial ─────────────────────────────────────────
    // LocalDate for date-only fields (no time component needed)
    @Column(name = "trial_start_date")
    private LocalDate trialStartDate;

    @Column(name = "trial_end_date")
    private LocalDate trialEndDate;

    // ── Billing Cycle ─────────────────────────────────
    @Column(name = "current_period_start")
    private LocalDate currentPeriodStart;

    @Column(name = "current_period_end")
    private LocalDate currentPeriodEnd;

    @Enumerated(EnumType.STRING)
    @Column(name = "billing_frequency", nullable = false)
    @Builder.Default
    private Billingfrequency billingFrequency = Billingfrequency.MONTHLY;

    // ── Cancellation ──────────────────────────────────
    // TRUE = will cancel at end of period, not immediately
    @Column(name = "cancel_at_period_end", nullable = false)
    @Builder.Default
    private Boolean cancelAtPeriodEnd = false;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Column(name = "cancellation_reason",columnDefinition = "TEXT")
    private String cancellationReason;

    // ── Payment Failure Tracking ──────────────────────
    // How many times we have retried a failed payment
    @Column(name = "payment_retry_count", nullable = false)
    @Builder.Default
    private Integer paymentRetryCount = 0;

    // When the next retry attempt should happen
    @Column(name = "next_retry_at")
    private LocalDateTime nextRetryAt;

    // Grace period — access continues even after payment fails
    @Column(name = "grace_period_ends_at")
    private LocalDateTime gracePeriodEndsAt;

    // ── Lifecycle ─────────────────────────────────────
    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "expired_at")
    private  LocalDateTime expiredAt;

    // ── Timestamps ────────────────────────────────────
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // ── Relationships ─────────────────────────────────
    @OneToMany(mappedBy = "subscription",cascade = CascadeType.ALL)
    @Builder.Default
    private List<BillflowInvoice> Invoices = new ArrayList<>();

}
