package com.marta.onboarding.scheduler;

import com.marta.onboarding.domain.Task;
import com.marta.onboarding.domain.enums.NotificationCategory;
import com.marta.onboarding.domain.enums.NotificationChannel;
import com.marta.onboarding.domain.enums.TaskStatus;
import com.marta.onboarding.repository.TaskRepository;
import com.marta.onboarding.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationScheduler {

    private final TaskRepository taskRepository;
    private final NotificationService notificationService;

    /**
     * DEADLINE_REMINDER: tasks due in the next 24 hours (§6)
     */
    @Scheduled(cron = "0 0 9 * * *")
    @Transactional(readOnly = true)
    public void sendDeadlineReminders() {
        log.info("Sending deadline reminders...");
        Instant now = Instant.now();
        Instant tomorrow = now.plus(24, ChronoUnit.HOURS);
        List<Task> upcomingTasks = taskRepository.findUpcomingTasks(now, tomorrow);

        for (Task task : upcomingTasks) {
            if (task.getStatus() != TaskStatus.COMPLETED) {
                var intern = task.getCaseEntity().getIntern();
                if (intern != null && intern.isNotificationOptIn()) {
                    String dueStr = task.getDueDate() != null ?
                        " on " + task.getDueDate() : " soon";
                    notificationService.sendNotification(
                        intern.getId(),
                        "Upcoming deadline: " + task.getTitle(),
                        "Your task '" + task.getTitle() + "' is due" + dueStr + ". Please ensure it's completed on time.",
                        NotificationCategory.DEADLINE_REMINDER,
                        NotificationChannel.EMAIL,
                        "Task",
                        task.getId()
                    );
                }
            }
        }
        log.info("Sent deadline reminders for {} tasks", upcomingTasks.size());
    }

    /**
     * ITEM_OVERDUE: tasks past due date (§6)
     */
    @Scheduled(cron = "0 0 * * * *")
    @Transactional(readOnly = true)
    public void checkOverdueItems() {
        log.info("Checking for overdue items...");
        List<Task> overdueTasks = taskRepository.findOverdueTasks(Instant.now());

        for (Task task : overdueTasks) {
            var intern = task.getCaseEntity().getIntern();
            if (intern != null && intern.isNotificationOptIn()) {
                notificationService.sendNotification(
                    intern.getId(),
                    "Overdue: " + task.getTitle(),
                    "Your task '" + task.getTitle() + "' was due " +
                        task.getDueDate() + ". Please complete it immediately.",
                    NotificationCategory.ITEM_OVERDUE,
                    NotificationChannel.BOTH,
                    "Task",
                    task.getId()
                );
            }
        }
        log.info("Found {} overdue items", overdueTasks.size());
    }
}
