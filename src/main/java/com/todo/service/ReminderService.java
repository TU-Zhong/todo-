package com.todo.service;

import com.todo.model.Assignee;
import com.todo.model.Task;
import com.todo.storage.TaskStorage;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ReminderService {

    private final ScheduledExecutorService scheduler;
    private final TaskStorage storage;
    private final List<Task> allTasks;
    private final NotificationHelper notifier;

    public ReminderService(TaskStorage storage, List<Task> allTasks, NotificationHelper notifier) {
        this.storage = storage;
        this.allTasks = allTasks;
        this.notifier = notifier;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "reminder-poller");
            t.setDaemon(true);
            return t;
        });
    }

    public void start() {
        scheduler.scheduleAtFixedRate(this::checkReminders, 0, 10, TimeUnit.SECONDS);
    }

    private void checkReminders() {
        try {
            LocalDateTime now = LocalDateTime.now();
            boolean changed = false;
            List<Task> snapshot;
            synchronized (allTasks) {
                snapshot = new ArrayList<>(allTasks);
            }
            for (Task task : snapshot) {
                if (!task.isCompleted() && !task.isAbandoned()
                        && !task.isReminderNotified()
                        && task.getReminderDateTime() != null
                        && !task.getReminderDateTime().isAfter(now)) {
                    notifier.show(task);
                    task.setReminderNotified(true);
                    changed = true;
                }
                for (Assignee assignee : task.getAssignees()) {
                    if (!task.isCompleted() && !task.isAbandoned()
                            && assignee.getDeadline() != null
                            && !assignee.isReminderNotified()
                            && !assignee.getDeadline().isAfter(now)) {
                        notifier.show(task, assignee);
                        assignee.setReminderNotified(true);
                        changed = true;
                    }
                }
            }
            if (changed) {
                synchronized (allTasks) {
                    storage.save(allTasks);
                }
            }
        } catch (Exception e) {
            System.err.println("[Todo] 提醒轮询异常: " + e.getMessage());
        }
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }
}
