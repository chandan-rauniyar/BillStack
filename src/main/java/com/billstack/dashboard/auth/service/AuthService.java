package com.billstack.dashboard.auth.service;

import com.billstack.common.entity.Business;
import com.billstack.common.entity.BusinessUser;
import com.billstack.common.enums.BusinessStatus;
import com.billstack.common.enums.UserRole;
import com.billstack.common.repository.BusinessRepository;
import com.billstack.common.repository.BusinessUserRepository;
import com.billstack.dashboard.auth.dto.request.LoginRequest;
import com.billstack.dashboard.auth.dto.request.OnboardingRequest;
import com.billstack.dashboard.auth.dto.request.RegisterRequest;
import com.billstack.dashboard.auth.dto.response.LoginResponse;
import com.billstack.dashboard.auth.dto.response.OnboardingResponse;
import com.billstack.dashboard.auth.dto.response.RegisterResponse;
import com.billstack.dashboard.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;


@Service
@Slf4j
@RequiredArgsConstructor
public class AuthService {

    private final BusinessUserRepository userRepository;
    private final BusinessRepository businessRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;


    // ─────────────────────────────────────────────────
    // REGISTER — Step 1
    // Only saves user — no business yet
    // Business created in onboarding step
    // ─────────────────────────────────────────────────
    @Transactional
    public RegisterResponse register(RegisterRequest request){
        log.info("New registration attempt: {}", request.getEmail());

        // Check duplicate email
        if(userRepository.existsByEmail(request.getEmail()))
            throw new RuntimeException(
                "Email already registered " + request.getEmail()
        );

        // Generate email verification token
        String verifyToken = UUID.randomUUID().toString();

        // Save user only — no business yet
        BusinessUser user = BusinessUser.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .passwordHash(
                        passwordEncoder.encode(request.getPassword())
                )
                .role(UserRole.OWNER)
                .onboardingCompleted(false)
                .isActive(true)
                .emailVerified(false)
                .emailVerifyToken(verifyToken)
                .emailVerifyExpiry(LocalDateTime.now().plusHours(24))
                .build();

        // business is null — set later in onboarding

        BusinessUser saved = userRepository.save(user);

        // TODO: Send verification email with verifyToken
        // EmailService.sendVerificationEmail(request.getEmail(), verifyToken)
        log.info("Verify token for {}: {}", request.getEmail(), verifyToken);

        return RegisterResponse.builder()
                .userId(saved.getId())
                .fullName(saved.getFullName())
                .email(saved.getEmail())
                .message("Registration successful. " +
                        "Please verify your email to continue."
                )
                .build();
    }

    // ─────────────────────────────────────────────────
    // VERIFY EMAIL
    // After verification → redirect to onboarding
    // ─────────────────────────────────────────────────
    @Transactional
    public String verifyEmail(String token){
        BusinessUser user = userRepository.findByEmailVerifyToken(token)
                .orElseThrow(()->
                        new RuntimeException("Invalid or expired verification token"));

        if(user.getEmailVerifyExpiry().isBefore((LocalDateTime.now()))){
            throw new RuntimeException("Verification token expired. Please request a new one.");
        }

        // Mark email as verified
        user.setEmailVerified(true);
        user.setEmailVerifyToken(null);
        user.setEmailVerifyExpiry(null);
        userRepository.save(user);

        // Generate token so user can access onboarding
        // They should not need to login again after verifying
        String accessToken = jwtService.generateAccessToken(
                user.getEmail(),
                null, // yet business not set
                user.getRole().name()
        );

        log.info("Email verified for: {}", user.getEmail());
        // Return token — frontend will redirect to /onboarding

        return accessToken;
    }


    // ─────────────────────────────────────────────────
    // LOGIN
    // Returns onboardingRequired flag
    // Frontend checks this and redirects accordingly
    // ─────────────────────────────────────────────────
    public LoginResponse login(LoginRequest request){

        log.info("Login attempt: {}", request.getEmail());

        // Spring Security verifies password using BCrypt
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        BusinessUser user  = userRepository
                .findByEmail(request.getEmail())
                .orElseThrow(()-> new RuntimeException("User not found"));

        // Check email verified
//        if (!user.getEmailVerified()) {
//            throw new RuntimeException(
//                    "Please verify your email before logging in. " +
//
//                            "Check your inbox."
//            );
//        }
//
//        // Check account active
//        if (!user.getIsActive()) {
//            throw new RuntimeException(
//                    "Your account is deactivated. Please contact support."
//            );
//        }
        // In login() method — instead of RuntimeException use these

// Email not verified
        if (!user.getEmailVerified()) {
            throw new BadCredentialsException(
                    "Please verify your email before logging in."
            );
        }

// Account deactivated
        if (!user.getIsActive()) {
            throw new BadCredentialsException(
                    "Your account is deactivated. Please contact support."
            );
        }

        // Update last login
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        // Generate token
        // businessId is null if onboarding not done — that is fine
        Long businessId = user.getBusiness() != null
                ? user.getBusiness().getId() : null;

        String accessToken = jwtService.generateAccessToken(
                user.getEmail(),
                businessId,
                user.getRole().name()
        );

        String refreshToken = jwtService.generateRefreshToken(
                user.getEmail()
        );

        log.info("Login successful for: {}", request.getEmail());

        return LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(86400000L)
        // Tell frontend if onboarding is still pending
                .onboardingRequired(!user.getOnboardingCompleted())
                .user(
                        LoginResponse.UserInfo.builder()
                                .userId(user.getId())
                                .fullName(user.getFullName())
                                .email(user.getEmail())
                                .role(user.getRole().name())
                                .businessId(businessId)
                                .businessName(
                                        user.getBusiness()!= null ? user.getBusiness().getBusinessName() : null
                                )
                                .onboardingCompleted(user.getOnboardingCompleted())
                                .build()
                )
                .build();

    }

    // ─────────────────────────────────────────────────
    // ONBOARDING — Step 2 (for both normal and OAuth)
    // Creates business record
    // Links business to user
    // Returns new token with businessId included
    // ─────────────────────────────────────────────────
    @Transactional
    public OnboardingResponse completeOnboarding(String email, OnboardingRequest request){

    log.info("Completing onboarding for: {}", email);
        // Load current user from DB
        BusinessUser user = userRepository
                .findByEmail(email)
                .orElseThrow(()-> new RuntimeException("User not found"));

        // Check if already onboarded
        if(user.getOnboardingCompleted()){
            throw new RuntimeException("Onboarding already completed");
        }

        // Check company email not already taken
        if(businessRepository.existsByBusinessEmail(request.getCompanyEmail())){
            throw new RuntimeException("Company email already registered" + request.getCompanyEmail());
        }

        // Step 1 — Create business first to get id
        Business business = Business.builder()
                .businessName(request.getCompanyName())
                .businessEmail(request.getCompanyEmail())
                .businessType(request.getCompanyType())
                .websiteUrl(request.getWebsiteUrl())
                .status(BusinessStatus.ACTIVE)
                .isTestMode(true)
                .isDeleted(false)
                .verifiedAt(LocalDateTime.now())
                .build();
        Business savedBusiness = businessRepository.save(business);

        log.info("Business created: id={}", savedBusiness.getId());

        // Step 2 — Link business to user
        user.setBusiness(savedBusiness);
        user.setOnboardingCompleted(true);
        user.setRole(UserRole.OWNER);
        userRepository.save(user);

        log.info("User {} linked to business {}",
                email, savedBusiness.getId());

        // Step 3 — Generate new token with businessId now included
        // Old token had businessId = null
        // This new token has the real businessId

        String newAccessToken = jwtService.generateAccessToken(
                user.getEmail(),
                savedBusiness.getId(),
                user.getRole().name()
        );

        return OnboardingResponse.builder()
                .businessId(savedBusiness.getId())
                .businessName(savedBusiness.getBusinessName())
                .businessEmail(savedBusiness.getBusinessEmail())
                .accessToken(newAccessToken)
                .message("Company profile created successfully. " +
                        "Welcome to BillStack!"
                )
                .build();
    }
}
