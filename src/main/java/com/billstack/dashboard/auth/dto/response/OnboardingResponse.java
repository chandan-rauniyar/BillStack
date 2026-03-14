package com.billstack.dashboard.auth.dto.response;


import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class OnboardingResponse {
    private Long businessId;
    private String businessName;
    private String businessEmail;
    private String accessToken;
    // New token generated with businessId included
    // Frontend replaces old token with this
    private String message;
}
