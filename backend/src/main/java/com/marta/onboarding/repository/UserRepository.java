package com.marta.onboarding.repository;

import com.marta.onboarding.domain.User;
import com.marta.onboarding.domain.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    int countByUserStatus(com.marta.onboarding.domain.enums.UserStatus status);

    Optional<User> findByActivationCode(String activationCode);

    Optional<User> findByResetToken(String resetToken);

    Optional<User> findByMartaId(String martaId);

    boolean existsByEmail(String email);

    boolean existsByMartaId(String martaId);

    List<User> findByRole(Role role);

    @Query("SELECT u FROM User u JOIN u.cohorts c WHERE c.id = :cohortId AND u.role = 'INTERN'")
    List<User> findInternsByCohortId(@Param("cohortId") UUID cohortId);

    @Query("SELECT u FROM User u JOIN u.programs p WHERE p.id = :programId")
    List<User> findByProgramId(@Param("programId") UUID programId);

    @Query("SELECT u FROM User u WHERE u.role = 'POC' AND u.active = true")
    List<User> findAllActivePocs();
}
