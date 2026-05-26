# Task Overdue Feature Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add overdue task highlighting with color-coded badges and a toggleable overdue section pinned to the top of the task list.

**Architecture:** Two new helper methods detect task-level and assignee-level overdue status. The existing `TaskCell` gains left border styling and clickable badge labels. A new FXML `HBox` above the ListView acts as the overdue header with toggle. `refreshTaskList()` is extended to sort overdue tasks first and control header visibility.

**Tech Stack:** Java 11, JavaFX 17, Maven

---

### Task 1: Add overdue detection helpers

**Files:**
- Modify: `src/main/java/com/todo/controller/MainController.java` — add two methods after `filterTasks()`

- [ ] **Step 1: Add `isTaskOverdue` and `hasAssigneeOverdue` methods**

Insert after the `filterTasks()` method closing brace (line ~201), before `// ===== 任务 CRUD =====`:

```java
    private boolean isTaskOverdue(Task task) {
        return task.getDeadline() != null
                && task.getDeadline().isBefore(LocalDate.now())
                && !task.isCompleted();
    }

    private boolean hasAssigneeOverdue(Task task) {
        return task.getAssignees().stream().anyMatch(a ->
                a.getDeadline() != null
                        && a.getDeadline().isBefore(LocalDateTime.now())
                        && !a.isCompleted());
    }
```

- [ ] **Step 2: Add `import java.time.LocalDateTime` if not already present**

Check the imports section. `LocalDateTime` is already imported (line 36). No change needed.

- [ ] **Step 3: Compile to verify**

Run: `mvn compile -q 2>&1`
Expected: no errors

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/todo/controller/MainController.java
git commit -m "feat: add overdue detection helper methods"
```

---

### Task 2: Add overdue section header to FXML

**Files:**
- Modify: `src/main/resources/main.fxml` — add overdue header HBox

- [ ] **Step 1: Add overdue header HBox in taskListContainer**

In `main.fxml`, inside the `taskListContainer` VBox, insert an HBox between `taskListLabel` and `taskListView`:

Change:
```xml
                    <Label text="任务列表" style="-fx-font-weight: bold; -fx-font-size: 16px;" fx:id="taskListLabel"/>
                    <ListView fx:id="taskListView" VBox.vgrow="ALWAYS"/>
```

To:
```xml
                    <Label text="任务列表" style="-fx-font-weight: bold; -fx-font-size: 16px;" fx:id="taskListLabel"/>
                    <HBox fx:id="overdueHeader" spacing="8" alignment="CENTER_LEFT"
                          style="-fx-background-color: #fff3f3; -fx-padding: 6 12; -fx-border-color: #f5c6cb; -fx-border-radius: 3; -fx-background-radius: 3;">
                        <Label fx:id="overdueCountLabel" style="-fx-text-fill: #d9534f; -fx-font-size: 13px;">
                            <text>⏰ 已超时 (0)</text>
                        </Label>
                        <Region HBox.hgrow="ALWAYS"/>
                        <Button fx:id="overdueToggleBtn" text="▲ 隐藏"
                                style="-fx-background-color: transparent; -fx-text-fill: #888; -fx-font-size: 12px; -fx-cursor: hand;"
                                onAction="#toggleOverdueSection"/>
                    </HBox>
                    <ListView fx:id="taskListView" VBox.vgrow="ALWAYS"/>
```

- [ ] **Step 2: Compile to verify FXML parses correctly**

Run: `mvn compile -q 2>&1`
Expected: no errors

- [ ] **Step 3: Commit**

```bash
git add src/main/resources/main.fxml
git commit -m "feat: add overdue section header to task list FXML"
```

---

### Task 3: Modify TaskCell for overdue badges and color bars

**Files:**
- Modify: `src/main/java/com/todo/controller/MainController.java` — update `TaskCell` inner class

- [ ] **Step 1: Wire FXML fields for overdue header**

Add fields to MainController class (near the other `@FXML` declarations, around line 77):

```java
    @FXML private HBox overdueHeader;
    @FXML private Label overdueCountLabel;
    @FXML private Button overdueToggleBtn;
```

- [ ] **Step 2: Add overdue section toggle field and handler**

Add field near other state fields (around line 85):

```java
    private boolean showOverdueSection = true;
```

Add the toggle handler method (place near `toggleCompletedView()`, around line 450):

```java
    @FXML
    private void toggleOverdueSection() {
        showOverdueSection = !showOverdueSection;
        refreshTaskList();
    }
```

- [ ] **Step 3: Update TaskCell to display overdue badges and color bars**

Replace the `TaskCell` inner class (lines 476-569). The new version adds overdue badges and left border styling:

```java
    private class TaskCell extends ListCell<Task> {
        private final CheckBox checkBox = new CheckBox();
        private final Label titleLabel = new Label();
        private final Label priorityBadge = new Label();
        private final Label taskOverdueBadge = new Label("任务超时");
        private final Label assigneeOverdueBadge = new Label("责任人超时");
        private final HBox badgeBox = new HBox(4, taskOverdueBadge, assigneeOverdueBadge);
        private final Region spacer = new Region();
        private final HBox hbox = new HBox(8, checkBox, priorityBadge, titleLabel, spacer, badgeBox);

        public TaskCell() {
            HBox.setHgrow(spacer, Priority.ALWAYS);
            badgeBox.setAlignment(Pos.CENTER_RIGHT);

            taskOverdueBadge.setStyle("-fx-background-color: #d9534f; -fx-text-fill: white; -fx-padding: 1 6; -fx-background-radius: 3; -fx-font-size: 10px;");
            taskOverdueBadge.setCursor(javafx.scene.Cursor.HAND);
            taskOverdueBadge.setOnMouseClicked(e -> {
                Task task = getItem();
                if (task != null) {
                    taskListView.getSelectionModel().select(task);
                    detailTabPane.getSelectionModel().select(0);
                }
                e.consume();
            });

            assigneeOverdueBadge.setStyle("-fx-background-color: #f0ad4e; -fx-text-fill: white; -fx-padding: 1 6; -fx-background-radius: 3; -fx-font-size: 10px;");
            assigneeOverdueBadge.setCursor(javafx.scene.Cursor.HAND);
            assigneeOverdueBadge.setOnMouseClicked(e -> {
                Task task = getItem();
                if (task != null) {
                    taskListView.getSelectionModel().select(task);
                    detailTabPane.getSelectionModel().select(1);
                }
                e.consume();
            });

            checkBox.setOnAction(e -> {
                Task task = getItem();
                if (task != null) {
                    task.setCompleted(checkBox.isSelected());
                    storage.save(allTasks);
                    refreshTaskList();
                }
            });

            setOnDragDetected(event -> {
                if (getItem() == null) return;
                Dragboard db = startDragAndDrop(TransferMode.MOVE);
                ClipboardContent content = new ClipboardContent();
                content.putString(String.valueOf(getIndex()));
                db.setContent(content);
                event.consume();
            });

            setOnDragOver(event -> {
                if (event.getGestureSource() != this
                        && event.getDragboard().hasString()) {
                    event.acceptTransferModes(TransferMode.MOVE);
                    setStyle("-fx-border-color: #4a90d9; -fx-border-width: 0 0 2 0;");
                }
                event.consume();
            });

            setOnDragExited(event -> setStyle(""));

            setOnDragDropped(event -> {
                Dragboard db = event.getDragboard();
                if (db.hasString()) {
                    int fromIndex = Integer.parseInt(db.getString());
                    int toIndex = getIndex();
                    if (fromIndex != toIndex) {
                        ObservableList<Task> items = taskListView.getItems();
                        Task moved = items.remove(fromIndex);
                        items.add(toIndex, moved);
                        for (int i = 0; i < allTasks.size(); i++) {
                            allTasks.get(i).setOrder(i);
                        }
                        storage.save(allTasks);
                    }
                    event.setDropCompleted(true);
                } else {
                    event.setDropCompleted(false);
                }
                event.consume();
            });
        }

        @Override
        protected void updateItem(Task task, boolean empty) {
            super.updateItem(task, empty);
            if (empty || task == null) {
                setGraphic(null);
                setStyle("");
            } else {
                checkBox.setSelected(task.isCompleted());
                titleLabel.setText(task.getTitle());
                if (task.isCompleted()) {
                    titleLabel.setStyle("-fx-text-fill: #999; -fx-strikethrough: true;");
                } else {
                    titleLabel.setStyle("");
                }
                String priority = task.getPriority();
                if (priority != null) {
                    priorityBadge.setVisible(true);
                    priorityBadge.setText(priority);
                    switch (priority) {
                        case "高":
                            priorityBadge.setStyle("-fx-background-color: #d9534f; -fx-text-fill: white; -fx-padding: 1 6; -fx-background-radius: 3; -fx-font-size: 10px;");
                            break;
                        case "中":
                            priorityBadge.setStyle("-fx-background-color: #f0ad4e; -fx-text-fill: white; -fx-padding: 1 6; -fx-background-radius: 3; -fx-font-size: 10px;");
                            break;
                        case "低":
                            priorityBadge.setStyle("-fx-background-color: #5bc0de; -fx-text-fill: white; -fx-padding: 1 6; -fx-background-radius: 3; -fx-font-size: 10px;");
                            break;
                    }
                } else {
                    priorityBadge.setVisible(false);
                }

                boolean taskOd = isTaskOverdue(task);
                boolean assigneeOd = hasAssigneeOverdue(task);
                taskOverdueBadge.setVisible(taskOd);
                assigneeOverdueBadge.setVisible(assigneeOd);

                if (taskOd) {
                    setStyle("-fx-border-color: transparent transparent transparent #d9534f; -fx-border-width: 0 0 0 3;");
                } else if (assigneeOd) {
                    setStyle("-fx-border-color: transparent transparent transparent #f0ad4e; -fx-border-width: 0 0 0 3;");
                } else {
                    setStyle("");
                }

                setGraphic(hbox);
            }
        }
    }
```

- [ ] **Step 4: Add import for `javafx.scene.Cursor`**

Add to imports at top of file:

```java
import javafx.scene.Cursor;
```

- [ ] **Step 5: Compile to verify**

Run: `mvn compile -q 2>&1`
Expected: no errors

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/todo/controller/MainController.java
git commit -m "feat: add overdue badges and color bars to TaskCell"
```

---

### Task 4: Add overdue sorting and header visibility in refreshTaskList

**Files:**
- Modify: `src/main/java/com/todo/controller/MainController.java` — update `refreshTaskList()`

- [ ] **Step 1: Update `refreshTaskList()` to sort overdue first and toggle header**

Replace the existing `refreshTaskList()` method (lines 169-185):

```java
    private void refreshTaskList() {
        Task previouslySelected = taskListView.getSelectionModel().getSelectedItem();
        List<Task> filtered = filterTasks();
        if (showOverdueSection && !filtered.isEmpty()
                && filtered.stream().anyMatch(t -> isTaskOverdue(t) || hasAssigneeOverdue(t))) {
            List<Task> sorted = new java.util.ArrayList<>(filtered);
            sorted.sort((a, b) -> {
                boolean aOd = isTaskOverdue(a) || hasAssigneeOverdue(a);
                boolean bOd = isTaskOverdue(b) || hasAssigneeOverdue(b);
                if (aOd && !bOd) return -1;
                if (!aOd && bOd) return 1;
                return 0;
            });
            taskListView.getItems().setAll(sorted);
            long count = sorted.stream().filter(t -> isTaskOverdue(t) || hasAssigneeOverdue(t)).count();
            overdueCountLabel.setText("⏰ 已超时 (" + count + ")");
            overdueHeader.setVisible(true);
            overdueHeader.setManaged(true);
            overdueToggleBtn.setText("▲ 隐藏");
        } else {
            taskListView.getItems().setAll(filtered);
            overdueHeader.setVisible(false);
            overdueHeader.setManaged(false);
        }

        if (previouslySelected != null && filtered.contains(previouslySelected)) {
            taskListView.getSelectionModel().select(previouslySelected);
        } else if (!filtered.isEmpty()) {
            taskListView.getSelectionModel().select(0);
        } else {
            clearDetailPanel();
        }

        if (showingCompleted) {
            refreshCompletedView();
        }
    }
```

- [ ] **Step 2: Compile to verify**

Run: `mvn compile -q 2>&1`
Expected: no errors

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/todo/controller/MainController.java
git commit -m "feat: sort overdue tasks first, toggle overdue section header"
```

---

### Task 5: Full build and smoke test

**Files:**
- No code changes, just build and verify

- [ ] **Step 1: Package the jar**

Run: `mvn clean package -q -DskipTests 2>&1 && cp target/todo-app.jar ./todo-app.jar && echo "BUILD OK"`
Expected: BUILD OK

- [ ] **Step 2: Launch and verify**

```bash
java -jar todo-app.jar > app-test.log 2>&1 &
sleep 5
# check it's running
if tasklist 2>/dev/null | grep -qi java; then
    echo "App launched successfully"
fi
```

Expected: App starts, no crash, overdue header visible (showing "⏰ 已超时 (0)" if no overdue tasks), badges appear on tasks with past deadlines

- [ ] **Step 3: Kill test instance**

```bash
powershell -Command "Get-Process -Name java*,javaw* -ErrorAction SilentlyContinue | Stop-Process -Force" 2>/dev/null
```

- [ ] **Step 4: Commit (if any fixes)**

Only if issues were found and fixed during testing.

---

### Implementation Order

Execute tasks in order: 1 → 2 → 3 → 4 → 5. Each task builds on the previous one and produces a compilable state.
