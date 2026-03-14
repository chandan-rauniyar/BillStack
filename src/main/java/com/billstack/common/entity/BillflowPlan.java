package com.billstack.common.entity;


import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "billflow_plans")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BillflowPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ── Plan Identity ─────────────────────────────────
    // example: "Starter", "Growth", "Enterprise"
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    // ── Pricing ───────────────────────────────────────
    // BigDecimal is always used for money — never double or float
    @Column(name = "monthly_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal monthlyPrice;

    @Column(name = "yearly_price", precision = 10, scale = 2)
    private BigDecimal yearlyPrice;

    @Column(name = "currency", nullable = false, length = 3)
    @Builder.Default
    private String currency = "INR";

    // ── Platform Limits ───────────────────────────────
    // How many end customers this business can register
    @Column(name = "max_customers", nullable = false)
    private Integer maxCustomers;

    // API call quota per month
    @Column(name = "max_api_calls_month", nullable = false)
    private Integer maxApiCallsMonth;

    // How many plans the business can create for their customers
    @Column(name = "max_plans", nullable = false)
    private Integer maxPlans;

    @Column(name = "max_team_members", nullable = false)
    @Builder.Default
    private Integer maxTeamMembers = 3;

    // ── Feature Flags ─────────────────────────────────
    @Column(name = "webhook_enabled", nullable = false)
    @Builder.Default
    private Boolean webhookEnabled = true;

    @Column(name = "analytics_enabled", nullable = false)
    @Builder.Default
    private Boolean analyticsEnabled = true;

    @Column(name = "pdf_invoice_enabled", nullable = false)
    @Builder.Default
    private Boolean pdfInvoiceEnabled = true;

    // ── Visibility ────────────────────────────────────
    // is_active = can new businesses subscribe to this plan
    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    // is_visible = show on public pricing page
    @Column(name = "is_visible", nullable = false)
    @Builder.Default
    private Boolean isVisible = true;

    // ── Timestamps ────────────────────────────────────
    @CreationTimestamp
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // ── Relationships ─────────────────────────────────
    @OneToMany(mappedBy = "billflowPlan")
    @Builder.Default
    private List<BillflowSubscription> subscriptions = new ArrayList<>();

}

