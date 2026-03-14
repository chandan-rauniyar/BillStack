package com.billstack.common.entity;


import com.billstack.common.enums.Apikeytype;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "api_keys")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApiKey {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ── Relationship ──────────────────────────────────
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    // ── Key Details ───────────────────────────────────
    // TEST or LIVE
    @Enumerated(EnumType.STRING)
    @Column(name = "key_type", nullable = false, length = 10)
    private Apikeytype keyType;

    // Full API key value stored (hash in production)
    // example: sk_live_a1b2c3d4e5f6g7h8i9j0
    @Column(name = "api_key", nullable = false, unique = true, length = 255)
    private String apiKey;

    // Prefix shown in dashboard UI
    // example: sk_test_ or sk_live_
    @Column(name = "key_prefix", nullable = false, length = 20)
    private String keyPrefix;

    // ── Status ────────────────────────────────────────
    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    // ── Usage Tracking ────────────────────────────────
    @Column(name = "last_used_at")
    private LocalDateTime lastUsedAt;

    // Incremented every time this key is used for an API call
    @Column(name = "total_requests", nullable = false)
    @Builder.Default
    private Long totalRequests = 0L;

    // ── Timestamps ────────────────────────────────────
    @CreationTimestamp
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    // Set when business regenerates their key
    @Column(name = "revoked_at")
    private LocalDateTime revokedAt;

}
