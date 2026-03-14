package com.billstack.dashboard.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;


@Getter
@Setter
public class OnboardingRequest {

    @NotBlank(message = "Company name is required")
    private String companyName;

    @NotBlank(message = "Company email is required")
    @Email(message = "Invalid Company email formate")
    private String companyEmail;


    private  String companyType;
    private String websiteUrl;
}
