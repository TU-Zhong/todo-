# Reminder Feature Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add per-task reminder with system tray notification + in-app popup, triggered by a user-configurable LocalDateTime field.

**Architecture:** Background polling thread (ScheduledExecutorService, 30s interval) scans tasks for expired reminders. NotificationHelper handles dual delivery (SystemTray + JavaFX Alert). New `reminderDateTime` and `reminderNotified` fields on Task model persisted via Gson.

**Tech Stack:** Java 11, JavaFX 17, Gson 2.10.1, jfxtras-controls 17.0.0, java.awt.SystemTray

**Spec:** `docs/superpowers/specs/2026-05-23-reminder-feature-design.md`

---

### Task 1: Add jfxtras dependency

**Files:**
- Modify: `pom.xml`

- [ ] **Step 1: Add jfxtras-controls dependency to pom.xml**

Insert after the existing `gson` dependency closing tag `</dependency>` (line 36):

```xml
        <dependency>
            <groupId>org.jfxtras</groupId>
            <artifactId>jfxtras-controls</artifactId>
            <version>17.0.0</version>
        </dependency>
```

- [ ] **Step 2: Verify dependency resolves**

Run: `mvn dependency:resolve -q`
Expected: BUILD SUCCESS, no errors about jfxtras

- [ ] **Step 3: Commit**

```bash
git add pom.xml
git commit -m "build: add jfxtras-controls dependency for DateTimePicker"
```

---

### Task 2: Add reminder fields to Task model

**Files:**
- Modify: `src/main/java/com/todo/model/Task.java`

- [ ] **Step 1: Add import and fields to Task.java**

Add import after existing `java.time.LocalDate`:
```java
import java.time.LocalDateTime;
```

Add fields after `private String notes;` (line 43):
```java
    private LocalDateTime reminderDateTime;
    private boolean reminderNotified;
```

- [ ] **Step 2: Initialize new fields in constructors**

In the no-arg constructor, add after `this.notes = "";`:
```java
        this.reminderDateTime = null;
        this.reminderNotified = false;
```

- [ ] **Step 3: Add getters and setters**

Add after the `notes` getter/setter block (line 44):
```java
    public LocalDateTime getReminderDateTime() { return reminderDateTime; }
    public void setReminderDateTime(LocalDateTime reminderDateTime) { this.reminderDateTime = reminderDateTime; }

    public boolean isReminderNotified() { return reminderNotified; }
    public void setReminderNotified(boolean reminderNotified) { this.reminderNotified = reminderNotified; }
```

- [ ] **Step 4: Compile to verify**

Run: `mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/todo/model/Task.java
git commit -m "feat: add reminderDateTime and reminderNotified fields to Task"
```

---

### Task 3: Add LocalDateTime Gson adapter to TaskStorage

**Files:**
- Modify: `src/main/java/com/todo/storage/TaskStorage.java`

- [ ] **Step 1: Add import for LocalDateTime**

Add after existing `java.time.LocalDate` import:
```java
import java.time.LocalDateTime;
```

The existing import for `java.time.format.DateTimeFormatter` is already present — no change needed.

- [ ] **Step 2: Register LocalDateTimeAdapter on GsonBuilder**

In the constructor, add `.registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())` after the existing `.registerTypeAdapter(LocalDate.class, ...)` call. The constructor becomes:

```java
    public TaskStorage() {
        gson = new GsonBuilder()
                .registerTypeAdapter(LocalDate.class, new LocalDateAdapter())
                .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
                .setPrettyPrinting()
                .create();
    }
```

- [ ] **Step 3: Add LocalDateTimeAdapter inner class**

Add after the `LocalDateAdapter` inner class closing brace (after line 67):

```java
    private static class LocalDateTimeAdapter implements JsonSerializer<LocalDateTime>, JsonDeserializer<LocalDateTime> {
        @Override
        public JsonElement serialize(LocalDateTime src, Type typeOfSrc, JsonSerializationContext context) {
            return new JsonPrimitive(src.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        }

        @Override
        public LocalDateTime deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context)
                throws JsonParseException {
            return LocalDateTime.parse(json.getAsString(), DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        }
    }
```

- [ ] **Step 4: Compile to verify**

Run: `mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/todo/storage/TaskStorage.java
git commit -m "feat: add LocalDateTime Gson adapter for reminder serialization"
```

---

### Task 4: Create NotificationHelper

**Files:**
- Create: `src/main/java/com/todo/service/NotificationHelper.java`

- [ ] **Step 1: Create the service package directory**

```bash
mkdir -p src/main/java/com/todo/service
```

- [ ] **Step 2: Write NotificationHelper.java**

```java
package com.todo.service;

import com.todo.model.Task;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;

import java.awt.SystemTray;
import java.awt.Toolkit;
import java.awt.TrayIcon;

public class NotificationHelper {

    private TrayIcon trayIcon;

    public NotificationHelper() {
        initTray();
    }

    private void initTray() {
        if (!SystemTray.isSupported()) {
            return;
        }
        try {
            java.awt.Image image = Toolkit.getDefaultToolkit()
                    .getImage(getClass().getResource("/icon.png"));
            if (image.getWidth(null) < 0) {
                image = Toolkit.getDefaultToolkit()
                        .createImage(new byte[0]);
            }
            trayIcon = new TrayIcon(image, "Todo 提醒");
            trayIcon.setImageAutoSize(true);
            SystemTray.getSystemTray().add(trayIcon);
        } catch (Exception ignored) {
            // System tray unavailable, degrade to alert-only
        }
    }

    public void show(Task task) {
        String content = formatContent(task);

        // System tray notification
        if (trayIcon != null) {
            trayIcon.displayMessage("任务提醒", content, TrayIcon.MessageType.INFO);
        }

        // In-app Alert (must run on JavaFX thread)
        Platform.runLater(() -> {
            Alert alert = new Alert(AlertType.INFORMATION);
            alert.setTitle("任务提醒");
            alert.setHeaderText(task.getTitle());
            alert.setContentText(content);
            alert.show();
        });
    }

    private String formatContent(Task task) {
        StringBuilder sb = new StringBuilder();
        if (task.getScheduledTime() != null) {
            sb.append("安排日期: ").append(task.getScheduledTime()).append("\n");
        }
        if (task.getDeadline() != null) {
            sb.append("截止日期: ").append(task.getDeadline()).append("\n");
        }
        if (task.getNotes() != null && !task.getNotes().isEmpty()) {
            sb.append("备注: ").append(task.getNotes());
        }
        return sb.toString().trim();
    }
}
```

- [ ] **Step 3: Compile to verify**

Run: `mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/todo/service/NotificationHelper.java
git commit -m "feat: add NotificationHelper for system tray and in-app alerts"
```

---

### Task 5: Create ReminderService

**Files:**
- Create: `src/main/java/com/todo/service/ReminderService.java`

- [ ] **Step 1: Write ReminderService.java**

```java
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

    public ReminderService(TaskStorage storage, List<Task> allTasks) {
        this.storage = storage;
        this.allTasks = allTasks;
        this.notifier = new NotificationHelper();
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
```

- [ ] **Step 2: Compile to verify**

Run: `mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/todo/service/ReminderService.java
git commit -m "feat: add ReminderService with 30s polling for task reminders"
```

---

### Task 6: Add DateTimePicker to FXML and controller

**Files:**
- Modify: `src/main/resources/main.fxml`
- Modify: `src/main/java/com/todo/controller/MainController.java`

- [ ] **Step 1: Add LocalDateTimePicker import and @FXML field to MainController**

Add import in MainController.java (alongside the existing javafx imports):
```java
import org.jfxtras.scene.control.LocalDateTimePicker;
```

Add field after `private TextArea detailNotes;`:
```java
    @FXML private LocalDateTimePicker detailReminderDateTime;
```

- [ ] **Step 2: Add reminderDateTime bindings to detail panel methods**

In `showTaskDetail()`, add after `detailNotes.setText(task.getNotes());`:
```java
        detailReminderDateTime.setLocalDateTime(task.getReminderDateTime());
```

In `clearDetailPanel()`, add after `detailNotes.clear();`:
```java
        detailReminderDateTime.setLocalDateTime(null);
```

- [ ] **Step 3: Save reminderDateTime in saveTaskDetail()**

In `saveTaskDetail()`, add after `selectedTask.setNotes(detailNotes.getText());`:
```java
        selectedTask.setReminderDateTime(detailReminderDateTime.getLocalDateTime());
```

- [ ] **Step 4: Add UI row to main.fxml**

Add FXML namespace import for jfxtras after the existing imports (after line 14 `<?import javafx.scene.layout.VBox?>`):
```xml
<?import org.jfxtras.scene.control.LocalDateTimePicker?>
```

Add after the deadline `DatePicker` closing tag (after `</DatePicker>` on the line following `fx:id="detailDeadline"`) and before the notes `Label`:
```xml
            <Label text="提醒时间（可选）"/>
            <LocalDateTimePicker fx:id="detailReminderDateTime" maxWidth="Infinity"/>
```

- [ ] **Step 5: Verify build**

Run: `mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 6: Commit**

```bash
git add src/main/resources/main.fxml src/main/java/com/todo/controller/MainController.java
git commit -m "feat: add reminder DateTimePicker to detail panel and controller bindings"
```

---

### Task 7: Integrate ReminderService lifecycle

**Files:**
- Modify: `src/main/java/com/todo/controller/MainController.java`
- Modify: `src/main/java/com/todo/Main.java`

- [ ] **Step 1: Add ReminderService import and field to MainController**

Add import in MainController.java after `com.todo.service.ReminderService`:
```java
import com.todo.service.ReminderService;
```

Add field after `private ViewMode currentView = ViewMode.DAILY;`:
```java
    private ReminderService reminderService;
```

- [ ] **Step 2: Create and start ReminderService in initialize()**

Add at the end of `initialize()` (after `refreshTaskList()`):
```java
        reminderService = new ReminderService(storage, allTasks);
        reminderService.start();
```

- [ ] **Step 3: Add shutdown() method to MainController**

Add method to MainController:
```java
    public void shutdown() {
        if (reminderService != null) {
            reminderService.shutdown();
        }
    }
```

- [ ] **Step 4: Wire window close to shutdown in Main.java**

Add import in Main.java:
```java
import com.todo.controller.MainController;
import javafx.fxml.FXMLLoader;
```

Replace the `start()` method body to expose the controller and register close handler:

```java
    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/main.fxml"));
        Parent root = loader.load();
        MainController controller = loader.getController();

        primaryStage.setTitle("Todo - 任务管理");
        primaryStage.setScene(new Scene(root));
        primaryStage.setOnCloseRequest(e -> controller.shutdown());
        primaryStage.show();
    }
```

Note: Remove the old `import javafx.fxml.FXMLLoader;` if it already exists (it does on line 3 of Main.java). The existing import is fine — don't duplicate it.

- [ ] **Step 5: Verify build**

Run: `mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/todo/controller/MainController.java src/main/java/com/todo/Main.java
git commit -m "feat: integrate ReminderService lifecycle (start on init, shutdown on close)"
```

---

### Task 8: End-to-end verification

- [ ] **Step 1: Run the app**

```bash
mvn javafx:run
```

- [ ] **Step 2: Manual test — add a task with reminder**

1. Enter a task title in the input field
2. Click "新增"
3. Select the task in the list
4. In the detail panel, click the DateTimePicker and set a reminder 1-2 minutes from now
5. Click "保存修改"
6. Wait for the reminder to fire

Expected: System tray notification + Alert popup appear with the task details.

- [ ] **Step 3: Manual test — app restart recovery**

1. Set a reminder for 1 minute in the past
2. Close the app
3. Reopen the app

Expected: Reminder fires within 30 seconds of startup.

- [ ] **Step 4: Manual test — no duplicate notifications**

After a reminder fires, wait another minute.

Expected: The same task does NOT fire again.
