package com.billstack.common.entity;


import com.billstack.common.enums.Paymentstatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "billflow_payments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BillflowPayment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ── Relationships ─────────────────────────────────
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "business_id",nullable = false)
    private Business business;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invoice_id", nullable = false)
    private BillflowInvoice invoice;

    // ── Amount ────────────────────────────────────────
    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;


    @Column(name = "currency", nullable = false, length = 3)
    @Builder.Default
    private String currency = "INR";

    // ── Status ────────────────────────────────────────
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    @Builder.Default
    private Paymentstatus status = Paymentstatus.PENDING;

    // ── Gateway Details ───────────────────────────────
    // "MOCK" in development, "RAZORPAY" in production
    @Column(name = "gateway_name", length = 50)
    private String gatewayName;

    // Payment ID returned by Razorpay: pay_Rxxxxxxxxx
    @Column(name = "gateway_payment_id", length = 255)
    private String gatewayPaymentId;

    // Order ID created before payment: order_xxxxxxxxx
    @Column(name = "gateway_order_id", length = 255)
    private String gatewayOrderId;

    // HMAC signature to verify payment is genuine
    @Column(name = "gateway_signature", length = 500)
    private String gatewaySignature;

    // ── Failure Details ───────────────────────────────
    @Column(name = "failure_reason", length = 255)
    private String failureReason;

    // Gateway specific error code
    @Column(name = "failure_code", length = 100)
    private String failureCode;

    // ── Retry Tracking ────────────────────────────────
    // Starts at 1, max 3 attempts before subscription cancelled
    @Column(name = "attempt_number", nullable = false)
    @Builder.Default
    private Integer attemptNumber = 1;

    // ── Timestamps ────────────────────────────────────
    @CreationTimestamp
    @Column(name = "initiated_at", nullable = false, updatable = false)
    private LocalDateTime initiatedAt;

    // Set when payment succeeds or permanently fails
    @Column(name = "completed_at")
    private LocalDateTime completedAt;



}
