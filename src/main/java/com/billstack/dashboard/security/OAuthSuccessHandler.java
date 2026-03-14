package com.billstack.dashboard.security;

import com.billstack.common.entity.BusinessUser;
import com.billstack.common.enums.UserRole;
import com.billstack.common.repository.BusinessUserRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Optional;


@Component
@Slf4j
@RequiredArgsConstructor
public class OAuthSuccessHandler implements AuthenticationSuccessHandler {


    private final BusinessUserRepository userRepository;
    private final JwtService jwtService;

    // Frontend URL from application.properties
    // example: http://localhost:3000
    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {

        // Get the user info Google sent us
        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();

        // Extract what Google provides

        String email = oAuth2User.getAttribute("email");
        String name = oAuth2User.getAttribute("name");
        String googleId = oAuth2User.getAttribute("sub");
        // "sub" is Google's unique user ID

        log.info("OAuth success for email: {}", email);

        // Check if user already exists in our DB
        // We match by EMAIL — not by provider
        // So Google + GitHub same email = same user
        Optional<BusinessUser> existingUser  =  userRepository.findByEmail(email);

        BusinessUser user;

        if(existingUser.isPresent()){
            // ── RETURNING USER ─────────────────────
            // User already registered before
            // Could have used email/password or OAuth before

            user = existingUser.get();

            user.setOauthProvider("google");
            user.setOauthProviderId(googleId);
            user.setEmailVerified(true);
            user.setLastLoginAt(LocalDateTime.now());
            userRepository.save(user);

            log.info("Existing user logged in via Google: {}", email);
        } else {
            // ── NEW USER ───────────────────────────
            // First time this email is seen
            // Create user record immediately
            // business_id = NULL for now (onboarding pending)

            user =  BusinessUser.builder()
                    .fullName(name)
                    .email(email)
                    .passwordHash(null) // no password for OAuth
                    .role(UserRole.OWNER)
                    .onboardingCompleted(false) // must fill company form
                    .isActive(true)
                    .emailVerified(true)   // Google verified the email
                    .oauthProvider("google")
                    .oauthProviderId(googleId)
                    .lastLoginAt(LocalDateTime.now())
                    .build();

            userRepository.save(user);
            log.info("New user created via Google OAuth: {}",email);
        }


        // here we send JWT token is url is not good but as beginner we do
        // we can use cookie to send JWT token
        // Generate JWT token

        String accessToken = jwtService.generateAccessToken(
                user.getEmail(),
                user.getBusiness() != null ? user.getBusiness().getId() : null,
                user.getRole().name()
        );

        // Decide where to redirect user
        if(!user.getOnboardingCompleted()){
            // User has not filled company details yet
            // Redirect to onboarding form with token
            // Frontend reads token from URL and stores it
            String redirectUrl = frontendUrl + "/onboarding?token=" + accessToken;
            response.sendRedirect(redirectUrl);
        } else {
            // User is fully set up
            // Redirect to dashboard with token
            String redirectUrl = frontendUrl + "/dashboard?token=" + accessToken;
            response.sendRedirect(redirectUrl);
        }
    }
}
