package com.example.lms.storage.repository;

import com.example.lms.storage.entity.FileMetadata;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FileMetadataRepository extends JpaRepository<FileMetadata, Long> {

    Optional<FileMetadata> findByStorageKey(String storageKey);

    Optional<FileMetadata> findByIdAndInstituteId(Long id, Long instituteId);
}
