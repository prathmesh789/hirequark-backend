package com.hirequark.backend.repository;

import com.hirequark.backend.entity.Job;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobRepository extends JpaRepository<Job, Long> {
    List<Job> findByTitleContainingIgnoreCase(String keyword);

    List<Job> findByRecruiterId(Long recruiterId);
}
