package com.todo.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public class Task {
    private String id;
    private String title;
    private LocalDate scheduledTime;
    private LocalDate deadline;
    private boolean isCompleted;
    private String notes;
    private LocalDateTime reminderDateTime;
    private boolean reminderNotified;

    public Task() {
        this.id = UUID.randomUUID().toString();
        this.title = "";
        this.scheduledTime = LocalDate.now();
        this.deadline = null;
        this.isCompleted = false;
        this.notes = "";
        this.reminderDateTime = null;
        this.reminderNotified = false;
    }

    public Task(String title) {
        this();
        this.title = title;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public LocalDate getScheduledTime() { return scheduledTime; }
    public void setScheduledTime(LocalDate scheduledTime) { this.scheduledTime = scheduledTime; }

    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }

    public boolean isCompleted() { return isCompleted; }
    public void setCompleted(boolean completed) { isCompleted = completed; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public LocalDateTime getReminderDateTime() { return reminderDateTime; }
    public void setReminderDateTime(LocalDateTime reminderDateTime) { this.reminderDateTime = reminderDateTime; }

    public boolean isReminderNotified() { return reminderNotified; }
    public void setReminderNotified(boolean reminderNotified) { this.reminderNotified = reminderNotified; }
}
