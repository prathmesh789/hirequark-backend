package com.hirequark.backend.service;

import com.hirequark.backend.entity.Job;
import com.hirequark.backend.entity.User;
import com.hirequark.backend.exception.ForbiddenOperationException;
import com.hirequark.backend.exception.JobNotFoundException;
import com.hirequark.backend.exception.ResourceNotFoundException;
import com.hirequark.backend.repository.ApplicationRepository;
import com.hirequark.backend.repository.JobRepository;
import com.hirequark.backend.repository.UserRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobServiceImpl implements JobService {

    private final JobRepository jobRepository;
    private final UserRepository userRepository;
    private final ApplicationRepository applicationRepository;

    public JobServiceImpl(
            JobRepository jobRepository,
            UserRepository userRepository,
            ApplicationRepository applicationRepository) {
        this.jobRepository = jobRepository;
        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
    }

    @Override
    @Transactional
    public Job createJob(Job job, String recruiterEmail) {
        User recruiter = userRepository.findByEmailIgnoreCase(recruiterEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter account not found."));

        job.setId(null);
        job.setRecruiter(recruiter);
        if (job.getPostedDate() == null) {
            job.setPostedDate(LocalDate.now());
        }
        return jobRepository.save(job);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Job> getAllJobs() {
        return jobRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Job> getJobsByRecruiter(String recruiterEmail) {
        User recruiter = userRepository.findByEmailIgnoreCase(recruiterEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter account not found."));
        return jobRepository.findByRecruiterId(recruiter.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public Job getJobById(Long id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new JobNotFoundException("Job not found with ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Job> searchJobsByTitle(String keyword) {
        return jobRepository.findByTitleContainingIgnoreCase(keyword);
    }

    @Override
    @Transactional
    public Job updateJob(Long id, Job updatedJob, String recruiterEmail) {
        Job existingJob = getJobById(id);
        verifyRecruiterOwnership(existingJob, recruiterEmail);

        existingJob.setTitle(updatedJob.getTitle());
        existingJob.setCompany(updatedJob.getCompany());
        existingJob.setType(updatedJob.getType());
        existingJob.setDescription(updatedJob.getDescription());
        return jobRepository.save(existingJob);
    }

    @Override
    @Transactional
    public void deleteJob(Long id, String recruiterEmail) {
        Job existingJob = getJobById(id);
        verifyRecruiterOwnership(existingJob, recruiterEmail);
        applicationRepository.deleteByJobId(existingJob.getId());
        jobRepository.delete(existingJob);
    }

    private void verifyRecruiterOwnership(Job job, String recruiterEmail) {
        if (job.getRecruiter() != null
                && !job.getRecruiter().getEmail().equalsIgnoreCase(recruiterEmail)) {
            throw new ForbiddenOperationException("You can only modify or delete jobs you posted.");
        }
    }
}
