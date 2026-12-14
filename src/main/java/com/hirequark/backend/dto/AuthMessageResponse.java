package com.hirequark.backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuthMessageResponse {

    private String message;
    private String email;
    private boolean otpRequired;
    private UserResponse user;
    private String token;
    private String demoOtp;

    public AuthMessageResponse() {
    }

    public AuthMessageResponse(String message, String email, boolean otpRequired, UserResponse user) {
        this(message, email, otpRequired, user, null, null);
    }

    public AuthMessageResponse(
            String message, String email, boolean otpRequired, UserResponse user, String demoOtp) {
        this(message, email, otpRequired, user, null, demoOtp);
    }

    public AuthMessageResponse(
            String message,
            String email,
            boolean otpRequired,
            UserResponse user,
            String token,
            String demoOtp) {
        this.message = message;
        this.email = email;
        this.otpRequired = otpRequired;
        this.user = user;
        this.token = token;
        this.demoOtp = demoOtp;
    }

    public String getMessage() {
        return message;
    }

    public String getEmail() {
        return email;
    }

    public boolean isOtpRequired() {
        return otpRequired;
    }

    public UserResponse getUser() {
        return user;
    }

    public String getToken() {
        return token;
    }

    public String getDemoOtp() {
        return demoOtp;
    }
}
