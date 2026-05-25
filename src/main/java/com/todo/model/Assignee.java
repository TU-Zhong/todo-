package com.todo.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Assignee {
    private String name;
    private String responsibility;
    private LocalDateTime deadline;
    private LocalDateTime createdAt;
    private boolean isCompleted;
    private boolean reminderNotified;

    public Assignee() {
        this.name = "";
        this.responsibility = "";
        this.deadline = null;
        this.createdAt = LocalDateTime.now();
        this.isCompleted = false;
        this.reminderNotified = false;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getResponsibility() { return responsibility; }
    public void setResponsibility(String responsibility) { this.responsibility = responsibility; }

    public LocalDateTime getDeadline() { return deadline; }
    public void setDeadline(LocalDateTime deadline) { this.deadline = deadline; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public boolean isCompleted() { return isCompleted; }
    public void setCompleted(boolean completed) { isCompleted = completed; }

    public boolean isReminderNotified() { return reminderNotified; }
    public void setReminderNotified(boolean reminderNotified) { this.reminderNotified = reminderNotified; }
}
