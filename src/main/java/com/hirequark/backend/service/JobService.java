package com.hirequark.backend.service;

import com.hirequark.backend.entity.Job;
import java.util.List;

public interface JobService {

    Job createJob(Job job, String recruiterEmail);

    List<Job> getAllJobs();

    List<Job> getJobsByRecruiter(String recruiterEmail);

    Job getJobById(Long id);

    List<Job> searchJobsByTitle(String keyword);

    Job updateJob(Long id, Job updatedJob, String recruiterEmail);

    void deleteJob(Long id, String recruiterEmail);
}
