package com.marta.onboarding.repository;

import com.marta.onboarding.domain.Cohort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CohortRepository extends JpaRepository<Cohort, UUID> {

    Optional<Cohort> findByName(String name);

    boolean existsByName(String name);

    List<Cohort> findByStartDateBetween(LocalDate start, LocalDate end);

    @Query("SELECT c FROM Cohort c WHERE c.startDate <= CURRENT_DATE AND c.endDate >= CURRENT_DATE")
    List<Cohort> findActiveCohorts();
}
