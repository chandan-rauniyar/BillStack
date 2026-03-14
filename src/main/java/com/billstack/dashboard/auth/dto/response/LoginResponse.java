package com.billstack.dashboard.auth.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class LoginResponse {
    private String accessToken;
    private String refreshToken;
    private String tokenType;
    private Long expiresIn;
    private Boolean onboardingRequired;
    // TRUE = redirect to /onboarding
    // FALSE = go to dashboard
    private UserInfo user;

    @Getter
    @Setter
    @Builder
    public static class UserInfo {
        private Long userId;
        private String fullName;
        private String email;
        private String role;
        private Long businessId;        // NULL if onboarding not done
        private String businessName;    // NULL if onboarding not done
        private Boolean onboardingCompleted;
    }
}
