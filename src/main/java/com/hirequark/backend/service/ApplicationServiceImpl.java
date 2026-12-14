package com.hirequark.backend.service;

import com.hirequark.backend.dto.ApplicationResponse;
import com.hirequark.backend.entity.Application;
import com.hirequark.backend.entity.ApplicationStatus;
import com.hirequark.backend.entity.Job;
import com.hirequark.backend.entity.Role;
import com.hirequark.backend.entity.User;
import com.hirequark.backend.exception.DuplicateResourceException;
import com.hirequark.backend.exception.ForbiddenOperationException;
import com.hirequark.backend.exception.JobNotFoundException;
import com.hirequark.backend.exception.ResourceNotFoundException;
import com.hirequark.backend.repository.ApplicationRepository;
import com.hirequark.backend.repository.JobRepository;
import com.hirequark.backend.repository.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApplicationServiceImpl implements ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final JobRepository jobRepository;

    public ApplicationServiceImpl(
            ApplicationRepository applicationRepository,
            UserRepository userRepository,
            JobRepository jobRepository) {
        this.applicationRepository = applicationRepository;
        this.userRepository = userRepository;
        this.jobRepository = jobRepository;
    }

    @Override
    @Transactional
    public ApplicationResponse applyForJob(Long jobId, String candidateEmail) {
        User candidate = userRepository.findByEmailIgnoreCase(candidateEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate account not found."));

        if (candidate.getRole() != Role.CANDIDATE) {
            throw new ForbiddenOperationException("Only candidates can apply for jobs.");
        }

        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new JobNotFoundException("Job not found with ID: " + jobId));

        if (applicationRepository.existsByCandidateIdAndJobId(candidate.getId(), job.getId())) {
            throw new DuplicateResourceException("You have already applied for \"" + job.getTitle() + "\".");
        }

        Application application = new Application(candidate, job);
        Application saved = applicationRepository.save(application);
        return ApplicationResponse.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationResponse> getCandidateApplications(String candidateEmail) {
        User candidate = userRepository.findByEmailIgnoreCase(candidateEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate account not found."));

        return applicationRepository.findByCandidateIdOrderByAppliedDateDesc(candidate.getId())
                .stream()
                .map(ApplicationResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationResponse> getApplicantsForJob(Long jobId, String recruiterEmail) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new JobNotFoundException("Job not found with ID: " + jobId));

        verifyRecruiterAccess(job, recruiterEmail);

        return applicationRepository.findByJobIdOrderByAppliedDateDesc(job.getId())
                .stream()
                .map(ApplicationResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public ApplicationResponse updateApplicationStatus(
            Long applicationId, ApplicationStatus status, String recruiterEmail) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with ID: " + applicationId));

        verifyRecruiterAccess(application.getJob(), recruiterEmail);

        application.setStatus(status);
        Application updated = applicationRepository.save(application);
        return ApplicationResponse.from(updated);
    }

    private void verifyRecruiterAccess(Job job, String recruiterEmail) {
        if (job.getRecruiter() != null
                && !job.getRecruiter().getEmail().equalsIgnoreCase(recruiterEmail)) {
            throw new ForbiddenOperationException("You can only view or update applicants for your own jobs.");
        }
    }
}
