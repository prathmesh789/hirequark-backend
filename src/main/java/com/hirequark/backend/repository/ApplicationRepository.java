package com.hirequark.backend.repository;

import com.hirequark.backend.entity.Application;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    boolean existsByCandidateIdAndJobId(Long candidateId, Long jobId);

    List<Application> findByCandidateIdOrderByAppliedDateDesc(Long candidateId);

    List<Application> findByJobIdOrderByAppliedDateDesc(Long jobId);

    long countByJobId(Long jobId);

    void deleteByJobId(Long jobId);
}
