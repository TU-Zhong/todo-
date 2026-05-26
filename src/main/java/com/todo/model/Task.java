package com.todo.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Task {
    private String id;
    private String title;
    private LocalDate scheduledTime;
    private LocalDateTime deadline;
    private boolean isCompleted;
    private String notes;
    private LocalDateTime reminderDateTime;
    private boolean reminderNotified;
    private String priority;
    private int order;
    private boolean isAbandoned;
    private String abandonReason;
    private List<Assignee> assignees;

    public Task() {
        this.id = UUID.randomUUID().toString();
        this.title = "";
        this.scheduledTime = LocalDate.now();
        this.deadline = null;
        this.isCompleted = false;
        this.notes = "";
        this.reminderDateTime = null;
        this.reminderNotified = false;
        this.priority = null;
        this.order = 0;
        this.isAbandoned = false;
        this.abandonReason = "";
        this.assignees = new ArrayList<>();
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

    public LocalDateTime getDeadline() { return deadline; }
    public void setDeadline(LocalDateTime deadline) { this.deadline = deadline; }

    public boolean isCompleted() { return isCompleted; }
    public void setCompleted(boolean completed) { isCompleted = completed; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public LocalDateTime getReminderDateTime() { return reminderDateTime; }
    public void setReminderDateTime(LocalDateTime reminderDateTime) { this.reminderDateTime = reminderDateTime; }

    public boolean isReminderNotified() { return reminderNotified; }
    public void setReminderNotified(boolean reminderNotified) { this.reminderNotified = reminderNotified; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public int getOrder() { return order; }
    public void setOrder(int order) { this.order = order; }

    public boolean isAbandoned() { return isAbandoned; }
    public void setAbandoned(boolean abandoned) { isAbandoned = abandoned; }

    public String getAbandonReason() { return abandonReason; }
    public void setAbandonReason(String abandonReason) { this.abandonReason = abandonReason; }

    public List<Assignee> getAssignees() { return assignees; }
    public void setAssignees(List<Assignee> assignees) { this.assignees = assignees; }
}
