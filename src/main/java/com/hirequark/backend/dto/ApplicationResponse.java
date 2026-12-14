package com.hirequark.backend.dto;

import com.hirequark.backend.entity.Application;
import com.hirequark.backend.entity.ApplicationStatus;
import java.time.LocalDate;

public class ApplicationResponse {

    private Long id;
    private Long jobId;
    private String jobTitle;
    private String company;
    private String jobType;
    private Long candidateId;
    private String candidateName;
    private String candidateEmail;
    private Integer yearsOfExperience;
    private String resumeUrl;
    private ApplicationStatus status;
    private LocalDate appliedDate;

    public ApplicationResponse() {
    }

    public static ApplicationResponse from(Application app) {
        ApplicationResponse dto = new ApplicationResponse();
        dto.id = app.getId();
        dto.jobId = app.getJob().getId();
        dto.jobTitle = app.getJob().getTitle();
        dto.company = app.getJob().getCompany();
        dto.jobType = app.getJob().getType();
        dto.candidateId = app.getCandidate().getId();
        dto.candidateName = app.getCandidate().getFullName();
        dto.candidateEmail = app.getCandidate().getEmail();
        dto.yearsOfExperience = app.getCandidate().getYearsOfExperience();
        dto.resumeUrl = app.getCandidate().getResumeUrl();
        dto.status = app.getStatus();
        dto.appliedDate = app.getAppliedDate();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public Long getJobId() {
        return jobId;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public String getCompany() {
        return company;
    }

    public String getJobType() {
        return jobType;
    }

    public Long getCandidateId() {
        return candidateId;
    }

    public String getCandidateName() {
        return candidateName;
    }

    public String getCandidateEmail() {
        return candidateEmail;
    }

    public Integer getYearsOfExperience() {
        return yearsOfExperience;
    }

    public String getResumeUrl() {
        return resumeUrl;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public LocalDate getAppliedDate() {
        return appliedDate;
    }
}
