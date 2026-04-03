package com.example.lms.user.repository;

import com.example.lms.common.enums.RoleType;
import com.example.lms.user.entity.User;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);

    long countByRole(RoleType role);

    long countByInstitute_IdAndRole(Long instituteId, RoleType role);

    @EntityGraph(attributePaths = "institute")
    Optional<User> findByEmail(String email);

    @EntityGraph(attributePaths = "institute")
    @Query("select u from User u left join fetch u.institute where u.id = :id")
    Optional<User> findDetailedById(@Param("id") Long id);

    @EntityGraph(attributePaths = "institute")
    Optional<User> findByIdAndInstitute_IdAndRole(Long id, Long instituteId, RoleType role);

    @EntityGraph(attributePaths = "institute")
    List<User> findAllByInstitute_IdAndRoleOrderByCreatedAtDesc(Long instituteId, RoleType role);

    @EntityGraph(attributePaths = "institute")
    List<User> findAllByIdIn(Collection<Long> ids);
}
