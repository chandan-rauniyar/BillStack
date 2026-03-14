package com.billstack.dashboard.auth.controller;

import com.billstack.common.response.ApiResponse;
import com.billstack.dashboard.auth.dto.request.LoginRequest;
import com.billstack.dashboard.auth.dto.request.OnboardingRequest;
import com.billstack.dashboard.auth.dto.request.RegisterRequest;
import com.billstack.dashboard.auth.dto.response.LoginResponse;
import com.billstack.dashboard.auth.dto.response.OnboardingResponse;
import com.billstack.dashboard.auth.dto.response.RegisterResponse;
import com.billstack.dashboard.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {
    private final AuthService authService;

    // ─────────────────────────────────────────────────
    // POST /auth/register
    // Step 1 of normal signup
    // Only name + email + password
    // No company details yet
    // ─────────────────────────────────────────────────
    // Request:
    // {
    //   "fullName": "Rahul Sharma",
    //   "email": "rahul@abccollege.com",
    //   "password": "Secret@123"
    // }
    //
    // Response 201:
    // {
    //   "success": true,
    //   "data": {
    //     "userId": 1,
    //     "email": "rahul@abccollege.com",
    //     "message": "Please verify your email"
    //   }
    // }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<RegisterResponse>> register(@Valid @RequestBody RegisterRequest request){
        RegisterResponse response = authService.register(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Registration successful. Please verify your email.",
                        response
                ));
    }

    // ─────────────────────────────────────────────────
    // POST /auth/verify-email?token=xxx
    // Called when user clicks link in email
    // Returns JWT so user goes directly to onboarding
    // No need to login again after verifying
    // ─────────────────────────────────────────────────
    // Response 200:
    // {
    //   "success": true,
    //   "data": {
    //     "accessToken": "eyJxxx",
    //     "redirectTo": "/onboarding"
    //   }
    // }
    @PostMapping("/verify-email")
    public ResponseEntity<ApiResponse<Object>> verifyEmail(
            @RequestParam String token) {

        String accessToken = authService.verifyEmail(token);

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Email verified successfully",
                        new java.util.HashMap<>() {{
                            put("accessToken", accessToken);
                            put("redirectTo", "/onboarding");
                        }}
                )
        );
    }


    // ─────────────────────────────────────────────────
    // POST /auth/login
    // Normal email + password login
    // Response includes onboardingRequired flag
    // Frontend checks this:
    //   TRUE  → redirect to /onboarding
    //   FALSE → redirect to /dashboard
    // ─────────────────────────────────────────────────
    // Request:
    // {
    //   "email": "rahul@abccollege.com",
    //   "password": "Secret@123"
    // }
    //
    // Response 200:
    // {
    //   "success": true,
    //   "data": {
    //     "accessToken": "eyJxxx",
    //     "refreshToken": "eyJxxx",
    //     "onboardingRequired": true,  ← frontend reads this
    //     "user": {
    //       "userId": 1,
    //       "fullName": "Rahul Sharma",
    //       "businessId": null,         ← null until onboarding done
    //       "onboardingCompleted": false
    //     }
    //   }
    // }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request){
        LoginResponse response = authService.login(request);

        return ResponseEntity.ok(
                ApiResponse.ok("Login successful", response)
        );
    }

    @PostMapping("/onboarding")
    public ResponseEntity<ApiResponse<OnboardingResponse>> completeOnboarding(
            @Valid @RequestBody OnboardingRequest request, @AuthenticationPrincipal UserDetails userDetails){

        // userDetails.getUsername() returns email
        // (we set email as username in UserDetailsService)
        OnboardingResponse response = authService.completeOnboarding(
                userDetails.getUsername(),
                request
        );


        return ResponseEntity.ok(
                ApiResponse.ok( "Company profile created. Welcome to BillStack!",
                        response)
        );
    }

    // ─────────────────────────────────────────────────
    // GET /auth/me
    // Returns current logged in user details
    // Frontend calls this on app load to check auth status
    // ─────────────────────────────────────────────────
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<Object>> me(
            @AuthenticationPrincipal UserDetails userDetails) {

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Current user",
                        new java.util.HashMap<>() {{
                            put("email", userDetails.getUsername());
                            put("authorities", userDetails.getAuthorities());
                        }}
                )
        );
    }

}
