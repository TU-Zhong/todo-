package com.todo.service;

import com.todo.model.Task;
import com.todo.storage.TaskStorage;

import java.time.LocalDateTime;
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
        scheduler.scheduleAtFixedRate(this::checkReminders, 0, 30, TimeUnit.SECONDS);
    }

    private void checkReminders() {
        LocalDateTime now = LocalDateTime.now();
        boolean changed = false;
        synchronized (allTasks) {
            for (Task task : allTasks) {
                if (!task.isReminderNotified()
                        && task.getReminderDateTime() != null
                        && !task.getReminderDateTime().isAfter(now)) {
                    notifier.show(task);
                    task.setReminderNotified(true);
                    changed = true;
                }
            }
            if (changed) {
                storage.save(allTasks);
            }
        }
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }
}
