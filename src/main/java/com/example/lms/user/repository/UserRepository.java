package com.example.lms.user.repository;

import com.example.lms.common.enums.RoleType;
import com.example.lms.user.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);

    long countByRole(RoleType role);

    @EntityGraph(attributePaths = "institute")
    Optional<User> findByEmail(String email);

    @EntityGraph(attributePaths = "institute")
    Optional<User> findDetailedById(Long id);
}

