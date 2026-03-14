package com.billstack.common.entity;

import com.billstack.common.enums.BusinessStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


@Entity
@Table(name = "businesses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Business {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private  Long id;

        // ── Identity ──────────────────────────────────────
        @Column(name = "business_name", nullable = false, length = 255)
        private String businessName;

        @Email
        @Column(name = "business_email", nullable = false, unique = true, length = 255)
        private  String businessEmail;

        @Column(name = "website_url", length = 255)
        private String websiteUrl;


        @Column(name = "business_type", length = 255)
        private  String businessType;

        // ── Status ────────────────────────────────────────
        // Stored as VARCHAR in DB, mapped to Java enum

        @Enumerated(EnumType.STRING)
        @Column(name = "status", nullable = false, length = 30)
        @Builder.Default
        private BusinessStatus status = BusinessStatus.PENDING_VERIFICATION;

        // ── Mode ──────────────────────────────────────────
        // TRUE = sandbox/test mode, FALSE = live production mode
        @Column(name = "is_test_mode", nullable = false)
        @Builder.Default
        private  Boolean isTestMode = true;

        // ── Timestamps ────────────────────────────────────
        // @CreationTimestamp sets value once when entity is first saved
        @CreationTimestamp
        @Column(name = "created_at", nullable = false, updatable = false)
        private LocalDateTime createdAt;

        // @UpdateTimestamp updates value every time entity is saved
        @UpdateTimestamp
        @Column(name = "updated_at", nullable = false)
        private LocalDateTime updatedAt;

        @Column(name = "verified_at")
        private LocalDateTime verifiedAt;

        @Column(name = "suspended_at")
        private LocalDateTime suspendedAt;

        // ── Soft Delete ───────────────────────────────────
        // We never hard delete businesses, only soft delete
        @Column(name = "is_deleted", nullable = false)
        @Builder.Default
        private Boolean isDeleted = false;

        @Column(name = "deleted_at")
        private LocalDateTime deletedAt;

        // ── Relationships ─────────────────────────────────
        // One business has many users
        // mappedBy = field name in BusinessUser entity
        // cascade = if we save business, also save its users
        // orphanRemoval = if user removed from list, delete from DB
        @OneToMany(
                mappedBy = "business",
                cascade = CascadeType.ALL,
                orphanRemoval = true,
                fetch = FetchType.LAZY
        )
        @Builder.Default
        private List<BusinessUser> users = new ArrayList<>();

        // One business has max 2 api keys (TEST + LIVE)
        @OneToMany(
                mappedBy = "business",
                cascade = CascadeType.ALL,
                orphanRemoval = true,
                fetch = FetchType.LAZY
        )
        @Builder.Default
        private List<ApiKey> apiKeys = new ArrayList<>();

        // One business has one subscription to BillFlow

        @OneToOne(mappedBy = "business", cascade = CascadeType.ALL)
        private BillflowSubscription billflowSubscription;

}
