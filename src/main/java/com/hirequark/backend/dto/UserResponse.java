package com.hirequark.backend.dto;

import com.hirequark.backend.entity.Role;
import com.hirequark.backend.entity.User;

public class UserResponse {

    private Long id;
    private String fullName;
    private String email;
    private Role role;
    private Integer yearsOfExperience;
    private String companyName;
    private String resumeUrl;
    private String photoUrl;
    private boolean emailVerified;

    public UserResponse() {
    }

    public static UserResponse from(User user) {
        UserResponse dto = new UserResponse();
        dto.id = user.getId();
        dto.fullName = user.getFullName();
        dto.email = user.getEmail();
        dto.role = user.getRole();
        dto.yearsOfExperience = user.getYearsOfExperience();
        dto.companyName = user.getCompanyName();
        dto.resumeUrl = user.getResumeUrl();
        dto.photoUrl = user.getPhotoUrl();
        dto.emailVerified = user.isEmailVerified();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }

    public Integer getYearsOfExperience() {
        return yearsOfExperience;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getResumeUrl() {
        return resumeUrl;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }
}
