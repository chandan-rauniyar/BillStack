package com.billstack.dashboard.auth.dto.response;


import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class RegisterResponse {

    private Long userId;
    private String fullName;
    private String email;
    private String message;
}
