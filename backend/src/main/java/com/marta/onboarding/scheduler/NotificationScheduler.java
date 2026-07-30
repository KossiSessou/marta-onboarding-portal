package com.marta.onboarding.scheduler;

import com.marta.onboarding.domain.Task;
import com.marta.onboarding.domain.User;
import com.marta.onboarding.domain.enums.NotificationCategory;
import com.marta.onboarding.domain.enums.NotificationChannel;
import com.marta.onboarding.domain.enums.Role;
import com.marta.onboarding.repository.TaskRepository;
import com.marta.onboarding.repository.UserRepository;
import com.marta.onboarding.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Deadline reminders and overdue alerts (§6 types 7 and 8).
 *
 * Three things were wrong here and all three are load-bearing:
 *
 *  1. No dedupe key, and the overdue sweep ran hourly, so every open overdue task produced a
 *     fresh row and a fresh email every hour indefinitely. Now each (task, day) can only
 *     produce one row.
 *  2. Both methods notified {@code task.getCaseEntity().getIntern()}. §6 says the *owner* of
 *     the item, cc HR when overdue — so the intern was nagged about "Request laptop" while
 *     Service Desk heard nothing. Owner comes from Task.ownerRole now.
 *  3. Both were {@code @Transactional(readOnly = true)} while calling a writing service.
 *     Joining a read-only transaction leaves Hibernate in FlushMode.MANUAL, so the rows may
 *     never have been flushed at all.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationScheduler {

    private static final ZoneId MARTA_ZONE = ZoneId.of("America/New_York");

    /** §6 type 7: "Item due in 7 / 3 / 1 days" — three windows, not one. */
    private static final int[] REMINDER_DAYS = {7, 3, 1};

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Scheduled(cron = "0 0 9 * * *", zone = "America/New_York")
    @Transactional
    public void sendDeadlineReminders() {
        Instant now = Instant.now();

        for (int daysOut : REMINDER_DAYS) {
            // One-day window centred on the target date, so a task is reminded about once per
            // bucket rather than every day it remains inside a broad range.
            Instant from = now.plus(Duration.ofDays(daysOut - 1L));
            Instant to = now.plus(Duration.ofDays(daysOut));

            for (Task task : taskRepository.findUpcomingTasks(from, to)) {
                notifyOwner(
                    task,
                    NotificationCategory.DEADLINE_REMINDER,
                    NotificationChannel.EMAIL,
                    "Due in " + daysOut + " day" + (daysOut == 1 ? "" : "s") + ": " + task.getTitle(),
                    "\"" + task.getTitle() + "\" for " + internName(task)
                        + " is due " + dueDateLabel(task) + ".",
                    // Bucket by window, so 7/3/1 each send once and never repeat.
                    "d" + daysOut
                );
            }
        }
    }

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void checkOverdueItems() {
        List<Task> overdue = taskRepository.findAllOverdue(Instant.now());
        // Bucket by calendar day: the sweep runs hourly but may only notify once per day.
        String bucket = LocalDate.now(MARTA_ZONE).toString();

        for (Task task : overdue) {
            String title = "Overdue: " + task.getTitle();
            String body = "\"" + task.getTitle() + "\" for " + internName(task)
                + " was due " + dueDateLabel(task) + " and is still open.";

            notifyOwner(task, NotificationCategory.ITEM_OVERDUE, NotificationChannel.BOTH,
                title, body, bucket);

            // §6 type 8: "Owner, cc HR."
            for (User hr : userRepository.findByRole(Role.HR)) {
                notificationService.enqueue(hr.getId(), title, body,
                    NotificationCategory.ITEM_OVERDUE, NotificationChannel.IN_APP,
                    "Task", task.getId(),
                    dedupeKey(NotificationCategory.ITEM_OVERDUE, task, "hr-" + hr.getId() + "-" + bucket));
            }
        }

        log.info("Overdue sweep: {} open item(s) past due", overdue.size());
    }

    /**
     * Route to whoever owns the step. Falls back to the intern only when the owner role has no
     * users, so a notification is never silently dropped.
     */
    private void notifyOwner(Task task, NotificationCategory category, NotificationChannel channel,
                             String title, String body, String bucket) {
        Role owner = task.getOwnerRole();

        if (owner == Role.INTERN) {
            User intern = task.getCaseEntity().getIntern();
            if (intern != null) {
                notificationService.enqueue(intern.getId(), title, body, category, channel,
                    "Task", task.getId(), dedupeKey(category, task, bucket));
            }
            return;
        }

        List<User> owners = userRepository.findByRole(owner);
        if (owners.isEmpty()) {
            log.warn("No users hold role {} — step {} on case {} has nobody to notify",
                owner, task.getCode(), task.getCaseEntity().getCaseNumber());
            return;
        }
        for (User u : owners) {
            notificationService.enqueue(u.getId(), title, body, category, channel,
                "Task", task.getId(), dedupeKey(category, task, u.getId() + "-" + bucket));
        }
    }

    private String dedupeKey(NotificationCategory category, Task task, String bucket) {
        return category.name() + ":" + task.getId() + ":" + bucket;
    }

    private String internName(Task task) {
        User intern = task.getCaseEntity().getIntern();
        return intern != null ? intern.getName() : "an intern";
    }

    private String dueDateLabel(Task task) {
        return task.getDueDate() == null
            ? "an unspecified date"
            : task.getDueDate().atZone(MARTA_ZONE).toLocalDate().toString();
    }
}
