package com.hirequark.backend.service;

import com.hirequark.backend.dto.AuthMessageResponse;
import com.hirequark.backend.dto.LoginRequest;
import com.hirequark.backend.dto.UserResponse;
import com.hirequark.backend.dto.VerifyOtpRequest;
import com.hirequark.backend.entity.User;
import org.springframework.web.multipart.MultipartFile;

public interface AuthService {

    AuthMessageResponse signup(
            String role,
            String fullName,
            String email,
            String password,
            Integer yearsOfExperience,
            String companyName,
            MultipartFile resumeFile,
            MultipartFile photoFile
    );

    AuthMessageResponse login(LoginRequest request);

    User verifyOtp(VerifyOtpRequest request);

    UserResponse getCurrentUser(String email);
}
