package com.hirequark.backend.service;

import com.hirequark.backend.dto.ApplicationResponse;
import com.hirequark.backend.entity.ApplicationStatus;
import java.util.List;

public interface ApplicationService {

    ApplicationResponse applyForJob(Long jobId, String candidateEmail);

    List<ApplicationResponse> getCandidateApplications(String candidateEmail);

    List<ApplicationResponse> getApplicantsForJob(Long jobId, String recruiterEmail);

    ApplicationResponse updateApplicationStatus(Long applicationId, ApplicationStatus status, String recruiterEmail);
}
