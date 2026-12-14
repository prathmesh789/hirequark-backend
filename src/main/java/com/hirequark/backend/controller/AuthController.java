package com.hirequark.backend.controller;

import com.hirequark.backend.dto.AuthMessageResponse;
import com.hirequark.backend.dto.LoginRequest;
import com.hirequark.backend.dto.UserResponse;
import com.hirequark.backend.dto.VerifyOtpRequest;
import com.hirequark.backend.entity.User;
import com.hirequark.backend.security.JwtAuthenticationFilter;
import com.hirequark.backend.security.JwtService;
import com.hirequark.backend.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final boolean cookieSecure;
    private final String cookieSameSite;

    public AuthController(
            AuthService authService,
            JwtService jwtService,
            @Value("${hirequark.cookie.secure:false}") boolean cookieSecure,
            @Value("${hirequark.cookie.same-site:}") String cookieSameSite) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.cookieSecure = cookieSecure;
        this.cookieSameSite = (cookieSameSite != null && !cookieSameSite.isBlank())
                ? cookieSameSite.trim()
                : (cookieSecure ? "None" : "Lax");
    }

    @PostMapping(value = "/signup", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AuthMessageResponse> signup(
            @RequestParam String role,
            @RequestParam String fullName,
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam(required = false) Integer yearsOfExperience,
            @RequestParam(required = false) String companyName,
            @RequestParam(value = "resume", required = false) MultipartFile resumeFile,
            @RequestParam(value = "photo", required = false) MultipartFile photoFile) {

        AuthMessageResponse response = authService.signup(
                role, fullName, email, password, yearsOfExperience, companyName, resumeFile, photoFile
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthMessageResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<AuthMessageResponse> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        User verifiedUser = authService.verifyOtp(request);
        String jwt = jwtService.generateToken(verifiedUser);

        ResponseCookie authCookie = ResponseCookie.from(JwtAuthenticationFilter.AUTH_COOKIE_NAME, jwt)
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/")
                .maxAge(jwtService.getExpirationSeconds())
                .sameSite(cookieSameSite)
                .partitioned(cookieSecure)
                .build();

        AuthMessageResponse response = new AuthMessageResponse(
                "OTP verified! Welcome, " + verifiedUser.getFullName() + ".",
                verifiedUser.getEmail(),
                false,
                UserResponse.from(verifiedUser),
                jwt,
                null
        );

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, authCookie.toString())
                .body(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<AuthMessageResponse> logout() {
        ResponseCookie clearCookie = ResponseCookie.from(JwtAuthenticationFilter.AUTH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .path("/")
                .maxAge(0)
                .sameSite(cookieSameSite)
                .partitioned(cookieSecure)
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, clearCookie.toString())
                .header("Clear-Site-Data", "\"cookies\", \"storage\", \"cache\"")
                .body(new AuthMessageResponse("You have been logged out.", null, false, null));
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(Authentication authentication) {
        return ResponseEntity.ok(authService.getCurrentUser(authentication.getName()));
    }
}
