package com.hirequark.backend.repository;

import com.hirequark.backend.entity.StoredFile;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoredFileRepository extends JpaRepository<StoredFile, Long> {

    Optional<StoredFile> findByCategoryAndFilename(String category, String filename);
}
