package com.hirequark.backend.config;

import com.hirequark.backend.entity.Job;
import com.hirequark.backend.repository.JobRepository;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private final JobRepository jobRepository;

    public DataSeeder(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    @Override
    public void run(String... args) {
        if (jobRepository.count() == 0) {
            jobRepository.saveAll(List.of(
                    new Job("Java Developer", "HireQuark", "Full-Time",
                            "Build scalable Core Java & Spring Boot backend services with PostgreSQL."),
                    new Job("Spring Boot Backend Developer", "HireQuark", "Remote",
                            "Design REST APIs, JPA data models, JWT security, and file storage pipelines."),
                    new Job("React Frontend Developer", "HireQuark", "Full-Time",
                            "Develop responsive React SPA interfaces with clean UX and API integration."),
                    new Job("Full Stack Java Developer", "HireQuark", "Remote",
                            "Own end-to-end features across React, Spring Boot, and PostgreSQL.")
            ));
        }
    }
}
