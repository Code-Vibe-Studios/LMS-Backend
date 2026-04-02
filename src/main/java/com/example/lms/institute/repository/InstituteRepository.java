package com.example.lms.institute.repository;

import com.example.lms.common.enums.Status;
import com.example.lms.institute.entity.Institute;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface InstituteRepository extends JpaRepository<Institute, Long>, JpaSpecificationExecutor<Institute> {

    boolean existsByCode(String code);

    boolean existsByEmail(String email);

    long countByStatus(Status status);
}

