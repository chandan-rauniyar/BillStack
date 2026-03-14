package com.billstack.common.response;


// This is the standard response wrapper for ALL APIs
// Every API returns this — success or error
// This makes frontend parsing consistent and predictable
//
// Success response looks like:
// {
//   "success": true,
//   "message": "Business registered successfully",
//   "data": { ... },
//   "timestamp": "2025-03-11T10:30:00"
// }
//
// Error response looks like:
// {
//   "success": false,
//   "message": "Email already registered",
//   "data": null,
//   "timestamp": "2025-03-11T10:30:00"
// }

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
// JsonInclude — don't include null fields in JSON response
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private boolean success;
    private String message;
    private T data;
    private LocalDateTime timestamp;

    // Private constructor — use static factory methods below

    private ApiResponse(boolean success, String message, T data){
        this.success = success;
        this.message = message;
        this.data = data;
        this.timestamp = LocalDateTime.now();
    }

    // Use this when everything is fine
    // ApiResponse.ok("Registered successfully", responseData)
    public static <T> ApiResponse<T> ok(String message, T data){
        return new ApiResponse<>(true, message, data);
    }

    // Use this when success but no data to return
    // ApiResponse.ok("Email verified successfully")

    public static <T> ApiResponse<T> ok(String message){
        return new ApiResponse<>(true, message, null);
    }


    // Use this when something goes wrong
    // ApiResponse.error("Email already registered")
    public static <T> ApiResponse<T> error(String message){
        return new ApiResponse<>(false, message, null);
    }
}
