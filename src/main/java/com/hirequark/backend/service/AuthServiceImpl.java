package com.hirequark.backend.service;

import com.hirequark.backend.dto.AuthMessageResponse;
import com.hirequark.backend.dto.LoginRequest;
import com.hirequark.backend.dto.UserResponse;
import com.hirequark.backend.dto.VerifyOtpRequest;
import com.hirequark.backend.entity.Role;
import com.hirequark.backend.entity.User;
import com.hirequark.backend.exception.DuplicateResourceException;
import com.hirequark.backend.exception.InvalidOperationException;
import com.hirequark.backend.exception.ResourceNotFoundException;
import com.hirequark.backend.exception.UnauthorizedException;
import com.hirequark.backend.repository.UserRepository;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AuthServiceImpl implements AuthService {

    private static final int OTP_EXPIRY_MINUTES = 5;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;
    private final EmailService emailService;
    private final boolean otpDemoMode;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            FileStorageService fileStorageService,
            EmailService emailService,
            @Value("${hirequark.otp.demo-mode:false}") boolean otpDemoMode) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.fileStorageService = fileStorageService;
        this.emailService = emailService;
        this.otpDemoMode = otpDemoMode;
    }

    @Override
    @Transactional
    public AuthMessageResponse signup(
            String roleStr,
            String fullName,
            String email,
            String password,
            Integer yearsOfExperience,
            String companyName,
            MultipartFile resumeFile,
            MultipartFile photoFile) {

        if (fullName == null || fullName.isBlank()) {
            throw new InvalidOperationException("Full name is required.");
        }
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new InvalidOperationException("A valid email address is required.");
        }
        if (password == null || password.length() < 8) {
            throw new InvalidOperationException("Password must be at least 8 characters long.");
        }

        Role role;
        try {
            role = Role.valueOf(roleStr.trim().toUpperCase());
        } catch (Exception ex) {
            throw new InvalidOperationException("Role must be CANDIDATE or RECRUITER.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with email " + normalizedEmail + " already exists.");
        }

        if (role == Role.CANDIDATE && (yearsOfExperience == null || yearsOfExperience < 0 || yearsOfExperience > 50)) {
            throw new InvalidOperationException("Candidates must provide yearsOfExperience between 0 and 50.");
        }
        if (role == Role.RECRUITER && (companyName == null || companyName.isBlank())) {
            throw new InvalidOperationException("Recruiters must provide a company name.");
        }

        User user = new User();
        user.setFullName(fullName.trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(role);

        if (role == Role.CANDIDATE) {
            user.setYearsOfExperience(yearsOfExperience);
            user.setResumeUrl(fileStorageService.storeResume(resumeFile));
        } else {
            user.setCompanyName(companyName.trim());
        }

        user.setPhotoUrl(fileStorageService.storePhoto(photoFile));
        user.setEmailVerified(false);

        String otp = generateSixDigitOtp();
        user.setOtpCode(otp);
        user.setOtpExpiresAt(LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES));

        userRepository.save(user);
        boolean sent = emailService.sendOtpEmail(user.getEmail(), user.getFullName(), otp, "Sign-Up");
        String exposedDemoOtp = (!sent && otpDemoMode) ? otp : null;

        return new AuthMessageResponse(
                "Account created for " + user.getFullName() + " (" + user.getRole() + ")! 6-digit OTP sent to " + user.getEmail() + ".",
                user.getEmail(),
                true,
                null,
                exposedDemoOtp
        );
    }

    @Override
    @Transactional
    public AuthMessageResponse login(LoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password."));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password.");
        }

        String otp = generateSixDigitOtp();
        user.setOtpCode(otp);
        user.setOtpExpiresAt(LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES));
        userRepository.save(user);

        boolean sent = emailService.sendOtpEmail(user.getEmail(), user.getFullName(), otp, "Login");
        String exposedDemoOtp = (!sent && otpDemoMode) ? otp : null;

        return new AuthMessageResponse(
                "6-digit login OTP sent to " + user.getEmail() + ".",
                user.getEmail(),
                true,
                null,
                exposedDemoOtp
        );
    }

    @Override
    @Transactional
    public User verifyOtp(VerifyOtpRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("No account found for email: " + normalizedEmail));

        if (user.getOtpCode() == null || user.getOtpExpiresAt() == null) {
            throw new InvalidOperationException("No active OTP found. Please sign up or log in again.");
        }
        if (LocalDateTime.now().isAfter(user.getOtpExpiresAt())) {
            throw new InvalidOperationException("OTP has expired. Please log in again to request a new code.");
        }
        if (!user.getOtpCode().equals(request.getOtp().trim())) {
            throw new InvalidOperationException("Invalid 6-digit OTP code.");
        }

        user.setEmailVerified(true);
        user.setOtpCode(null);
        user.setOtpExpiresAt(null);
        return userRepository.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
        return UserResponse.from(user);
    }

    private String generateSixDigitOtp() {
        return String.format("%06d", secureRandom.nextInt(1_000_000));
    }
}
