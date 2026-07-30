package com.marta.onboarding.repository;

import com.marta.onboarding.domain.Task;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.domain.enums.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface TaskRepository extends JpaRepository<Task, UUID> {

    @Query("SELECT t FROM Task t WHERE t.caseEntity.id = :caseId")
    List<Task> findByCaseId(@Param("caseId") UUID caseId);

    List<Task> findByStatus(TaskStatus status);

    @Query("SELECT t FROM Task t JOIN FETCH t.caseEntity c JOIN FETCH c.intern WHERE t.status != 'COMPLETED' AND t.dueDate < :now")
    List<Task> findOverdueTasks(@Param("now") Instant now);

    // NOT_STARTED only would silently stop reminding anyone once they moved a step to
    // IN_PROGRESS, so this covers every still-open status.
    @Query("SELECT t FROM Task t JOIN FETCH t.caseEntity c JOIN FETCH c.intern WHERE t.status != 'COMPLETED' AND t.dueDate BETWEEN :start AND :end")
    List<Task> findUpcomingTasks(@Param("start") Instant start, @Param("end") Instant end);

    @Query("SELECT COUNT(t) FROM Task t WHERE t.caseEntity.id = :caseId AND t.status = :status")
    long countByCaseIdAndStatus(@Param("caseId") UUID caseId, @Param("status") TaskStatus status);

    @Query("SELECT COUNT(t) FROM Task t WHERE t.caseEntity.id = :caseId")
    long countByCaseId(@Param("caseId") UUID caseId);

    /**
     * Steps on cases this POC supervises.
     *
     * Previously joined case_assignments, a table nothing ever populated — so this returned
     * empty for POCs, and the same query was (wrongly) used for interns, who are never in
     * that table either.
     */
    @Query("SELECT t FROM Task t JOIN FETCH t.caseEntity c JOIN FETCH c.intern WHERE c.pocUser.id = :userId AND t.status != 'COMPLETED' AND t.dueDate BETWEEN :start AND :end")
    List<Task> findUpcomingAssignedToUser(@Param("userId") UUID userId, @Param("start") Instant start, @Param("end") Instant end);

    @Query("SELECT t FROM Task t JOIN FETCH t.caseEntity c JOIN FETCH c.intern WHERE c.pocUser.id = :userId AND t.status != 'COMPLETED' AND t.dueDate < :now")
    List<Task> findOverdueAssignedToUser(@Param("userId") UUID userId, @Param("now") Instant now);

    /** The intern's own steps — scoped by case ownership, not by assignment. */
    @Query("SELECT t FROM Task t JOIN FETCH t.caseEntity c JOIN FETCH c.intern WHERE c.intern.id = :internId AND t.ownerRole = 'INTERN' AND t.status != 'COMPLETED' AND t.dueDate BETWEEN :start AND :end")
    List<Task> findUpcomingForIntern(@Param("internId") UUID internId, @Param("start") Instant start, @Param("end") Instant end);

    @Query("SELECT t FROM Task t JOIN FETCH t.caseEntity c JOIN FETCH c.intern WHERE c.intern.id = :internId AND t.ownerRole = 'INTERN' AND t.status != 'COMPLETED' AND t.dueDate < :now")
    List<Task> findOverdueForIntern(@Param("internId") UUID internId, @Param("now") Instant now);

    /**
     * §4's Service Desk queue: "One flat queue: Intern, Step, Due Date, Status."
     * Scoped by owner_role so the queue holds their steps, not every task in the system.
     */
    @Query("SELECT t FROM Task t JOIN FETCH t.caseEntity c JOIN FETCH c.intern WHERE t.ownerRole = :ownerRole AND t.status != 'COMPLETED' AND t.dueDate BETWEEN :start AND :end")
    List<Task> findUpcomingByOwnerRole(@Param("ownerRole") Role ownerRole, @Param("start") Instant start, @Param("end") Instant end);

    @Query("SELECT t FROM Task t JOIN FETCH t.caseEntity c JOIN FETCH c.intern WHERE t.ownerRole = :ownerRole AND t.status != 'COMPLETED' AND t.dueDate < :now")
    List<Task> findOverdueByOwnerRole(@Param("ownerRole") Role ownerRole, @Param("now") Instant now);

    @Query("SELECT t FROM Task t JOIN FETCH t.caseEntity c JOIN FETCH c.intern WHERE t.status != 'COMPLETED' AND t.status != 'BLOCKED' AND t.dueDate BETWEEN :start AND :end")
    List<Task> findAllUpcoming(@Param("start") Instant start, @Param("end") Instant end);

    @Query("SELECT t FROM Task t JOIN FETCH t.caseEntity c JOIN FETCH c.intern WHERE t.status != 'COMPLETED' AND t.dueDate < :now")
    List<Task> findAllOverdue(@Param("now") Instant now);
}
