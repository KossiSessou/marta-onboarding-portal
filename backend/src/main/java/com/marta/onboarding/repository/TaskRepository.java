package com.marta.onboarding.repository;

import com.marta.onboarding.domain.Task;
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

    @Query("SELECT t FROM Task t JOIN FETCH t.caseEntity c JOIN FETCH c.intern WHERE t.status = 'NOT_STARTED' AND t.dueDate BETWEEN :start AND :end")
    List<Task> findUpcomingTasks(@Param("start") Instant start, @Param("end") Instant end);

    @Query("SELECT COUNT(t) FROM Task t WHERE t.caseEntity.id = :caseId AND t.status = :status")
    long countByCaseIdAndStatus(@Param("caseId") UUID caseId, @Param("status") TaskStatus status);

    @Query("SELECT COUNT(t) FROM Task t WHERE t.caseEntity.id = :caseId")
    long countByCaseId(@Param("caseId") UUID caseId);

    @Query("SELECT t FROM Task t JOIN t.caseEntity c JOIN c.assignments a WHERE a.user.id = :userId AND a.active = true AND t.status != 'COMPLETED' AND t.dueDate BETWEEN :start AND :end")
    List<Task> findUpcomingAssignedToUser(@Param("userId") UUID userId, @Param("start") Instant start, @Param("end") Instant end);

    @Query("SELECT t FROM Task t JOIN t.caseEntity c JOIN c.assignments a WHERE a.user.id = :userId AND a.active = true AND t.status != 'COMPLETED' AND t.dueDate < :now")
    List<Task> findOverdueAssignedToUser(@Param("userId") UUID userId, @Param("now") Instant now);

    @Query("SELECT t FROM Task t JOIN FETCH t.caseEntity c JOIN FETCH c.intern WHERE t.status != 'COMPLETED' AND t.status != 'BLOCKED' AND t.dueDate BETWEEN :start AND :end")
    List<Task> findAllUpcoming(@Param("start") Instant start, @Param("end") Instant end);

    @Query("SELECT t FROM Task t JOIN FETCH t.caseEntity c JOIN FETCH c.intern WHERE t.status != 'COMPLETED' AND t.dueDate < :now")
    List<Task> findAllOverdue(@Param("now") Instant now);
}
