package com.billstack.common.entity;

import com.billstack.common.enums.UserRole;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "business_users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusinessUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ── Relationship ──────────────────────────────────
    // NULLABLE — user exists before business is created
    // Gets filled after onboarding form is submitted
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "business_id", nullable = true)
    private Business business;

    // ── Identity ──────────────────────────────────────
    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    // NULL for OAuth users — no password needed
    @Column(name = "password_hash")
    private String passwordHash;

    // ── Role ──────────────────────────────────────────
    // Self-registered users → always OWNER
    // Invited team members → ADMIN / DEVELOPER / FINANCE
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    @Builder.Default
    private UserRole role = UserRole.OWNER;

    // ── Onboarding ────────────────────────────────────
    // FALSE → user registered but did not fill company details yet
    // TRUE  → company details submitted, full dashboard access
    @Column(name = "onboarding_completed", nullable = false)
    @Builder.Default
    private Boolean onboardingCompleted = false;

    // ── Auth Flags ────────────────────────────────────
    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "email_verified", nullable = false)
    @Builder.Default
    private Boolean emailVerified = false;

    @Column(name = "email_verify_token")
    private String emailVerifyToken;

    @Column(name = "email_verify_expiry")
    private LocalDateTime emailVerifyExpiry;

    // ── OAuth ─────────────────────────────────────────
    // We match users by EMAIL not by provider
    // If same email used on Google and GitHub
    // same row is reused — no duplicate
    // oauth_provider stores the LAST used provider
    @Column(name = "oauth_provider", length = 50)
    private String oauthProvider;

    @Column(name = "oauth_provider_id", length = 255)
    private String oauthProviderId;

    // ── Password Reset ────────────────────────────────
    @Column(name = "reset_token")
    private String resetToken;

    @Column(name = "reset_token_expiry")
    private LocalDateTime resetTokenExpiry;

    @Column(name = "force_password_change", nullable = false)
    @Builder.Default
    private Boolean forcePasswordChange = false;

    // ── Timestamps ────────────────────────────────────
    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}