# Task Enhancements Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add task priority, assignee tracking, drag-and-drop reordering, and completed-items view to the JavaFX Todo app, with detail panel restructured into a TabPane.

**Architecture:** New `Assignee` model class for sub-task tracking. `Task` gains `priority`, `order`, and `assignees` fields. `main.fxml` right panel converted to TabPane with two tabs. `MainController` gains validation, assignee CRUD, drag-drop handlers, and completed-view toggle. `ReminderService` scans assignee deadlines; `NotificationHelper` gets an overloaded `show()` for assignee notifications.

**Tech Stack:** Java 11, JavaFX 17.0.6 (OpenJFX), Gson 2.10.1, Maven shade plugin

---

## File Structure

| File | Action | Responsibility |
|------|--------|----------------|
| `src/main/java/com/todo/model/Assignee.java` | Create | Sub-task entity with name, responsibility, deadline, isCompleted, reminderNotified, createdAt |
| `src/main/java/com/todo/model/Task.java` | Modify | +priority, +order, +assignees fields |
| `src/main/resources/main.fxml` | Modify | Right panel → TabPane; left nav +completed button; center +hidden completed TableView |
| `src/main/java/com/todo/controller/MainController.java` | Modify | Tab binding, priority combo, assignee CRUD, validation, drag-drop, completed view toggle |
| `src/main/java/com/todo/service/ReminderService.java` | Modify | +assignee deadline polling in checkReminders() |
| `src/main/java/com/todo/service/NotificationHelper.java` | Modify | +show(Task, Assignee) overload |

---

### Task 1: Create Assignee model class

**Files:**
- Create: `src/main/java/com/todo/model/Assignee.java`

- [ ] **Step 1: Write Assignee.java**

```java
package com.todo.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Assignee {
    private String name;
    private String responsibility;
    private LocalDate deadline;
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

    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public boolean isCompleted() { return isCompleted; }
    public void setCompleted(boolean completed) { isCompleted = completed; }

    public boolean isReminderNotified() { return reminderNotified; }
    public void setReminderNotified(boolean reminderNotified) { this.reminderNotified = reminderNotified; }
}
```

- [ ] **Step 2: Compile to verify**

```bash
cd "C:\Users\20229\Desktop\todo" && mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/todo/model/Assignee.java
git commit -m "feat: add Assignee model class"
```

---

### Task 2: Modify Task model — add priority, order, assignees

**Files:**
- Modify: `src/main/java/com/todo/model/Task.java`

- [ ] **Step 1: Add new fields and imports to Task.java**

Add the import:
```java
import java.util.ArrayList;
import java.util.List;
```

Add three fields after `private boolean reminderNotified;` (line 15):
```java
private String priority;
private int order;
private List<Assignee> assignees;
```

- [ ] **Step 2: Initialize new fields in both constructors**

In the no-arg constructor, add after `this.reminderNotified = false;`:
```java
this.priority = null;
this.order = 0;
this.assignees = new ArrayList<>();
```

- [ ] **Step 3: Add getters and setters**

Add after `setReminderNotified`:
```java
public String getPriority() { return priority; }
public void setPriority(String priority) { this.priority = priority; }

public int getOrder() { return order; }
public void setOrder(int order) { this.order = order; }

public List<Assignee> getAssignees() { return assignees; }
public void setAssignees(List<Assignee> assignees) { this.assignees = assignees; }
```

- [ ] **Step 4: Compile to verify**

```bash
cd "C:\Users\20229\Desktop\todo" && mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/todo/model/Task.java
git commit -m "feat: add priority, order, assignees fields to Task"
```

---

### Task 3: Restructure FXML — TabPane, completed view, new buttons

**Files:**
- Modify: `src/main/resources/main.fxml`

- [ ] **Step 1: Rewrite the FXML file**

Replace the entire file content with:

```xml
<?xml version="1.0" encoding="UTF-8"?>

<?import javafx.geometry.Insets?>
<?import javafx.scene.control.Button?>
<?import javafx.scene.control.ComboBox?>
<?import javafx.scene.control.DatePicker?>
<?import javafx.scene.control.Label?>
<?import javafx.scene.control.ListView?>
<?import javafx.scene.control.Separator?>
<?import javafx.scene.control.Tab?>
<?import javafx.scene.control.TabPane?>
<?import javafx.scene.control.TableView?>
<?import javafx.scene.control.TextArea?>
<?import javafx.scene.control.TextField?>
<?import javafx.scene.layout.BorderPane?>
<?import javafx.scene.layout.HBox?>
<?import javafx.scene.layout.VBox?>
<?import javafx.scene.layout.StackPane?>

<BorderPane xmlns="http://javafx.com/javafx"
            xmlns:fx="http://javafx.com/fxml"
            fx:controller="com.todo.controller.MainController"
            prefWidth="900" prefHeight="600">

    <!-- ===== 左侧导航栏 ===== -->
    <left>
        <VBox spacing="12" style="-fx-background-color: #f0f0f0; -fx-padding: 16;" prefWidth="160">
            <Label text="视图切换" style="-fx-font-weight: bold; -fx-font-size: 14px;"/>
            <Button text="每日视图" fx:id="dailyViewBtn" maxWidth="Infinity"
                    onAction="#switchToDailyView"
                    style="-fx-background-color: #4a90d9; -fx-text-fill: white;"/>
            <Button text="每周视图" fx:id="weeklyViewBtn" maxWidth="Infinity"
                    onAction="#switchToWeeklyView"/>

            <Separator/>

            <Label text="选择日期" style="-fx-font-weight: bold; -fx-font-size: 14px;"/>
            <DatePicker fx:id="datePicker" maxWidth="Infinity"
                        onAction="#onDateChanged"/>

            <Separator/>

            <Button text="已完成项目" fx:id="completedViewBtn" maxWidth="Infinity"
                    onAction="#toggleCompletedView"
                    style="-fx-background-color: #5bc0de; -fx-text-fill: white;"/>

            <Separator/>

            <Label fx:id="viewInfoLabel" style="-fx-font-size: 12px; -fx-text-fill: #666;" wrapText="true"/>
        </VBox>
    </left>

    <!-- ===== 右侧详情面板 ===== -->
    <right>
        <VBox spacing="12" style="-fx-background-color: #f8f8f8; -fx-padding: 16;" prefWidth="280"
              fx:id="detailPanel">
            <Label text="任务详情" style="-fx-font-weight: bold; -fx-font-size: 16px;"/>

            <TabPane fx:id="detailTabPane" VBox.vgrow="ALWAYS">
                <Tab text="基本信息" closable="false">
                    <VBox spacing="8" style="-fx-padding: 8 0 0 0;">
                        <Label text="标题"/>
                        <TextField fx:id="detailTitle" promptText="任务标题"/>

                        <Label text="安排日期"/>
                        <DatePicker fx:id="detailScheduledTime" maxWidth="Infinity"/>

                        <Label text="截止日期（可选）"/>
                        <DatePicker fx:id="detailDeadline" maxWidth="Infinity"/>

                        <Label text="任务等级"/>
                        <ComboBox fx:id="priorityCombo" maxWidth="Infinity" promptText="无"/>

                        <Label text="提醒时间（可选）"/>
                        <HBox spacing="8">
                            <DatePicker fx:id="reminderDatePicker" HBox.hgrow="ALWAYS" maxWidth="Infinity"/>
                            <ComboBox fx:id="reminderHourCombo" prefWidth="70" promptText="时"/>
                            <ComboBox fx:id="reminderMinuteCombo" prefWidth="70" promptText="分"/>
                        </HBox>

                        <Label text="备注"/>
                        <TextArea fx:id="detailNotes" promptText="任务备注..." prefHeight="80" wrapText="true"/>
                    </VBox>
                </Tab>

                <Tab text="责任人" closable="false">
                    <VBox spacing="8" style="-fx-padding: 8 0 0 0;">
                        <TableView fx:id="assigneeTableView" VBox.vgrow="ALWAYS" prefHeight="200">
                            <placeholder><Label text="暂无责任人"/></placeholder>
                        </TableView>

                        <HBox spacing="4">
                            <TextField fx:id="assigneeNameField" promptText="姓名" HBox.hgrow="ALWAYS" prefWidth="70"/>
                            <TextField fx:id="assigneeRespField" promptText="事项" HBox.hgrow="ALWAYS" prefWidth="70"/>
                            <DatePicker fx:id="assigneeDeadlinePicker" prefWidth="90" promptText="截止"/>
                            <Button text="+" onAction="#addAssignee"
                                    style="-fx-background-color: #5cb85c; -fx-text-fill: white; -fx-font-weight: bold;"/>
                        </HBox>
                    </VBox>
                </Tab>
            </TabPane>

            <Button text="保存修改" maxWidth="Infinity" onAction="#saveTaskDetail"
                    style="-fx-background-color: #5cb85c; -fx-text-fill: white;"/>
            <Button text="删除任务" maxWidth="Infinity" onAction="#deleteTask"
                    style="-fx-background-color: #d9534f; -fx-text-fill: white;"/>
        </VBox>
    </right>

    <!-- ===== 中部任务列表 ===== -->
    <center>
        <StackPane>
            <!-- 任务列表（默认可见） -->
            <VBox spacing="8" style="-fx-padding: 16;" fx:id="taskListContainer">
                <Label text="任务列表" style="-fx-font-weight: bold; -fx-font-size: 16px;" fx:id="taskListLabel"/>
                <ListView fx:id="taskListView" VBox.vgrow="ALWAYS"/>
                <HBox spacing="8">
                    <TextField fx:id="newTaskInput" promptText="输入新任务标题..." HBox.hgrow="ALWAYS"/>
                    <Button text="新增" onAction="#addTask"
                            style="-fx-background-color: #5cb85c; -fx-text-fill: white;"/>
                </HBox>
            </VBox>

            <!-- 已完成项目列表（默认隐藏） -->
            <VBox spacing="8" style="-fx-padding: 16;" fx:id="completedListContainer" visible="false">
                <Label text="已完成项目" style="-fx-font-weight: bold; -fx-font-size: 16px;"/>
                <TableView fx:id="completedTableView" VBox.vgrow="ALWAYS">
                    <placeholder><Label text="暂无已完成项目"/></placeholder>
                </TableView>
                <HBox spacing="8">
                    <Button text="返回任务列表" onAction="#toggleCompletedView"
                            style="-fx-background-color: #4a90d9; -fx-text-fill: white;"/>
                </HBox>
            </VBox>
        </StackPane>
    </center>

</BorderPane>
```

- [ ] **Step 2: Compile to verify FXML parses correctly**

```bash
cd "C:\Users\20229\Desktop\todo" && mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 3: Commit**

```bash
git add src/main/resources/main.fxml
git commit -m "feat: restructure FXML with TabPane detail panel and completed view"
```

---

### Task 4: Update MainController — add new FXML field bindings

**Files:**
- Modify: `src/main/java/com/todo/controller/MainController.java`

- [ ] **Step 1: Add new imports at top**

```java
import com.todo.model.Assignee;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
```

- [ ] **Step 2: Add new @FXML fields**

After the existing `@FXML private ComboBox<Integer> reminderMinuteCombo;` line, add:

```java
@FXML private ComboBox<String> priorityCombo;
@FXML private TabPane detailTabPane;
@FXML private TableView<Assignee> assigneeTableView;
@FXML private TextField assigneeNameField;
@FXML private TextField assigneeRespField;
@FXML private DatePicker assigneeDeadlinePicker;
@FXML private Button completedViewBtn;
@FXML private TableView<Task> completedTableView;
@FXML private VBox taskListContainer;
@FXML private VBox completedListContainer;
@FXML private Label taskListLabel;
```

- [ ] **Step 3: Add new instance variable**

Add below `private NotificationHelper notifier;`:

```java
private boolean showingCompleted = false;
```

- [ ] **Step 4: Initialize new controls in initialize()**

Add at the end of `initialize()`, before the closing `}` of the method:

```java
priorityCombo.getItems().addAll(null, "高", "中", "低");
priorityCombo.setCellFactory(listView -> new PriorityCell());
priorityCombo.setButtonCell(new PriorityCell());

initializeAssigneeTable();
initializeCompletedTable();
```

- [ ] **Step 5: Add PriorityCell inner class**

Add after the `TaskCell` inner class (before the final `}` of MainController):

```java
private static class PriorityCell extends javafx.scene.control.ListCell<String> {
    @Override
    protected void updateItem(String item, boolean empty) {
        super.updateItem(item, empty);
        if (empty || item == null) {
            setText("无");
            setStyle("");
        } else {
            setText(item);
            switch (item) {
                case "高": setStyle("-fx-background-color: #d9534f; -fx-text-fill: white;"); break;
                case "中": setStyle("-fx-background-color: #f0ad4e; -fx-text-fill: white;"); break;
                case "低": setStyle("-fx-background-color: #5bc0de; -fx-text-fill: white;"); break;
                default: setStyle(""); break;
            }
        }
    }
}
```

- [ ] **Step 6: Add initializeAssigneeTable() method**

```java
private void initializeAssigneeTable() {
    TableColumn<Assignee, String> nameCol = new TableColumn<>("姓名");
    nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
    nameCol.setCellFactory(TextFieldTableCell.forTableColumn());
    nameCol.setOnEditCommit(e -> e.getRowValue().setName(e.getNewValue()));
    nameCol.setPrefWidth(65);

    TableColumn<Assignee, String> respCol = new TableColumn<>("事项");
    respCol.setCellValueFactory(new PropertyValueFactory<>("responsibility"));
    respCol.setCellFactory(TextFieldTableCell.forTableColumn());
    respCol.setOnEditCommit(e -> e.getRowValue().setResponsibility(e.getNewValue()));
    respCol.setPrefWidth(65);

    TableColumn<Assignee, LocalDate> deadlineCol = new TableColumn<>("截止");
    deadlineCol.setCellValueFactory(new PropertyValueFactory<>("deadline"));
    deadlineCol.setPrefWidth(65);

    TableColumn<Assignee, Boolean> completedCol = new TableColumn<>("✓");
    completedCol.setCellValueFactory(new PropertyValueFactory<>("isCompleted"));
    completedCol.setCellFactory(CheckBoxTableCell.forTableColumn(completedCol));
    completedCol.setOnEditCommit(e -> e.getRowValue().setCompleted(e.getNewValue()));
    completedCol.setPrefWidth(30);
    completedCol.setResizable(false);

    TableColumn<Assignee, Void> deleteCol = new TableColumn<>("");
    deleteCol.setCellFactory(col -> new javafx.scene.control.TableCell<>() {
        private final Button btn = new Button("✕");
        {
            btn.setStyle("-fx-background-color: transparent; -fx-text-fill: #d9534f; -fx-font-weight: bold;");
            btn.setOnAction(e -> {
                Assignee a = getTableView().getItems().get(getIndex());
                if (selectedTask != null) {
                    selectedTask.getAssignees().remove(a);
                    refreshAssigneeTable();
                }
            });
        }
        @Override
        protected void updateItem(Void item, boolean empty) {
            super.updateItem(item, empty);
            setGraphic(empty ? null : btn);
        }
    });
    deleteCol.setPrefWidth(30);
    deleteCol.setResizable(false);

    assigneeTableView.getColumns().addAll(nameCol, respCol, deadlineCol, completedCol, deleteCol);
    assigneeTableView.setEditable(true);
}
```

- [ ] **Step 7: Add refreshAssigneeTable() method**

```java
private void refreshAssigneeTable() {
    if (selectedTask != null) {
        assigneeTableView.setItems(FXCollections.observableArrayList(selectedTask.getAssignees()));
    } else {
        assigneeTableView.setItems(FXCollections.observableArrayList());
    }
}
```

- [ ] **Step 8: Add initializeCompletedTable() method**

```java
private void initializeCompletedTable() {
    TableColumn<Task, String> titleCol = new TableColumn<>("标题");
    titleCol.setCellValueFactory(new PropertyValueFactory<>("title"));
    titleCol.setPrefWidth(200);

    TableColumn<Task, LocalDate> dateCol = new TableColumn<>("安排日期");
    dateCol.setCellValueFactory(new PropertyValueFactory<>("scheduledTime"));
    dateCol.setPrefWidth(100);

    TableColumn<Task, String> priorityCol = new TableColumn<>("等级");
    priorityCol.setCellValueFactory(new PropertyValueFactory<>("priority"));
    priorityCol.setPrefWidth(60);

    completedTableView.getColumns().addAll(titleCol, dateCol, priorityCol);
}
```

- [ ] **Step 9: Update showTaskDetail() to populate new controls**

Add to `showTaskDetail()`, before the reminder section:

```java
priorityCombo.setValue(task.getPriority());
refreshAssigneeTable();
```

- [ ] **Step 10: Update clearDetailPanel() to reset new controls**

Add to `clearDetailPanel()`:

```java
priorityCombo.setValue(null);
assigneeTableView.setItems(FXCollections.observableArrayList());
```

- [ ] **Step 11: Update saveTaskDetail() to persist new fields**

Add to `saveTaskDetail()`, before `storage.save(allTasks);`:

```java
selectedTask.setPriority(priorityCombo.getValue());
```

- [ ] **Step 12: Compile to verify**

```bash
cd "C:\Users\20229\Desktop\todo" && mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 13: Commit**

```bash
git add src/main/java/com/todo/controller/MainController.java
git commit -m "feat: add priority combo, assignee table, completed table bindings"
```

---

### Task 5: Update MainController — assignee add + inline row

**Files:**
- Modify: `src/main/java/com/todo/controller/MainController.java`

- [ ] **Step 1: Add addAssignee() handler**

```java
@FXML
private void addAssignee() {
    if (selectedTask == null) return;
    String name = assigneeNameField.getText().trim();
    if (name.isEmpty()) return;
    Assignee a = new Assignee();
    a.setName(name);
    a.setResponsibility(assigneeRespField.getText().trim());
    a.setDeadline(assigneeDeadlinePicker.getValue());
    selectedTask.getAssignees().add(a);
    refreshAssigneeTable();
    assigneeNameField.clear();
    assigneeRespField.clear();
    assigneeDeadlinePicker.setValue(null);
}
```

- [ ] **Step 2: Compile**

```bash
cd "C:\Users\20229\Desktop\todo" && mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 3: Commit**

```bash
git add src/main/java/com/todo/controller/MainController.java
git commit -m "feat: add assignee inline add handler"
```

---

### Task 6: Update MainController — validation on save

**Files:**
- Modify: `src/main/java/com/todo/controller/MainController.java`

- [ ] **Step 1: Add validation at the top of saveTaskDetail()**

Replace the body of `saveTaskDetail()` (currently begins `if (selectedTask == null) return;`) with:

```java
@FXML
private void saveTaskDetail() {
    if (selectedTask == null) return;

    // Validation
    String title = detailTitle.getText().trim();
    if (title.isEmpty()) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("校验失败");
        alert.setHeaderText("标题不能为空");
        alert.show();
        return;
    }

    LocalDate scheduled = detailScheduledTime.getValue();
    LocalDate deadline = detailDeadline.getValue();
    if (deadline != null && scheduled != null && deadline.isBefore(scheduled)) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("校验失败");
        alert.setHeaderText("截止日期不能早于安排日期");
        alert.show();
        return;
    }

    selectedTask.setTitle(title);
    selectedTask.setScheduledTime(scheduled);
    selectedTask.setDeadline(deadline);
    selectedTask.setNotes(detailNotes.getText());

    // Build reminderDateTime from DatePicker + hour/minute ComboBoxes
    LocalDate reminderDate = reminderDatePicker.getValue();
    Integer reminderHour = reminderHourCombo.getValue();
    Integer reminderMinute = reminderMinuteCombo.getValue();
    LocalDateTime newReminder = null;
    if (reminderDate != null && reminderHour != null && reminderMinute != null) {
        newReminder = LocalDateTime.of(reminderDate, LocalTime.of(reminderHour, reminderMinute));
    }

    // Reset notified flag when reminder time changes
    LocalDateTime oldReminder = selectedTask.getReminderDateTime();
    if (!java.util.Objects.equals(oldReminder, newReminder)) {
        selectedTask.setReminderNotified(false);
    }
    selectedTask.setReminderDateTime(newReminder);

    selectedTask.setPriority(priorityCombo.getValue());

    storage.save(allTasks);
    refreshTaskList();
}
```

- [ ] **Step 2: Add required import**

Ensure this import exists at the top of MainController.java (add if missing):
```java
import javafx.scene.control.Alert;
```

- [ ] **Step 3: Compile**

```bash
cd "C:\Users\20229\Desktop\todo" && mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/todo/controller/MainController.java
git commit -m "feat: add title and deadline validation on save"
```

---

### Task 7: Update MainController — drag-and-drop reordering

**Files:**
- Modify: `src/main/java/com/todo/controller/MainController.java`

- [ ] **Step 1: Update TaskCell inner class for drag-and-drop + priority badge**

Replace the existing `TaskCell` inner class (currently at end of MainController) with:

```java
private class TaskCell extends ListCell<Task> {
    private final CheckBox checkBox = new CheckBox();
    private final Label titleLabel = new Label();
    private final Label priorityBadge = new Label();
    private final HBox hbox = new HBox(8, checkBox, priorityBadge, titleLabel);

    public TaskCell() {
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
            javafx.scene.input.Dragboard db = startDragAndDrop(javafx.scene.input.TransferMode.MOVE);
            javafx.scene.input.ClipboardContent content = new javafx.scene.input.ClipboardContent();
            content.putString(String.valueOf(getIndex()));
            db.setContent(content);
            event.consume();
        });

        setOnDragOver(event -> {
            if (event.getGestureSource() != this
                    && event.getDragboard().hasString()) {
                event.acceptTransferModes(javafx.scene.input.TransferMode.MOVE);
                setStyle("-fx-border-color: #4a90d9; -fx-border-width: 0 0 2 0;");
            }
            event.consume();
        });

        setOnDragExited(event -> setStyle(""));

        setOnDragDropped(event -> {
            javafx.scene.input.Dragboard db = event.getDragboard();
            if (db.hasString()) {
                int fromIndex = Integer.parseInt(db.getString());
                int toIndex = getIndex();
                if (fromIndex != toIndex) {
                    ObservableList<Task> items = taskListView.getItems();
                    Task moved = items.remove(fromIndex);
                    items.add(toIndex, moved);
                    // Persist new order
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
            setGraphic(hbox);
        }
    }
}
```

- [ ] **Step 2: Add required imports if missing**

Ensure these imports exist in MainController.java:
```java
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
```

- [ ] **Step 3: Compile**

```bash
cd "C:\Users\20229\Desktop\todo" && mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/todo/controller/MainController.java
git commit -m "feat: add drag-and-drop reordering with priority badge in task list"
```

---

### Task 8: Update MainController — completed view toggle

**Files:**
- Modify: `src/main/java/com/todo/controller/MainController.java`

- [ ] **Step 1: Add toggleCompletedView() handler and refreshCompletedView()**

```java
@FXML
private void toggleCompletedView() {
    showingCompleted = !showingCompleted;
    if (showingCompleted) {
        taskListContainer.setVisible(false);
        completedListContainer.setVisible(true);
        completedViewBtn.setText("返回任务");
        completedViewBtn.setStyle("-fx-background-color: #4a90d9; -fx-text-fill: white;");
        refreshCompletedView();
    } else {
        taskListContainer.setVisible(true);
        completedListContainer.setVisible(false);
        completedViewBtn.setText("已完成项目");
        completedViewBtn.setStyle("-fx-background-color: #5bc0de; -fx-text-fill: white;");
    }
}

private void refreshCompletedView() {
    List<Task> completed = filterCompletedTasks();
    completedTableView.setItems(FXCollections.observableArrayList(completed));
}

private List<Task> filterCompletedTasks() {
    LocalDate date = datePicker.getValue();
    if (currentView == ViewMode.DAILY) {
        return allTasks.stream()
                .filter(t -> t.isCompleted() && t.getScheduledTime().equals(date))
                .collect(Collectors.toList());
    } else {
        LocalDate weekStart = date.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);
        return allTasks.stream()
                .filter(t -> t.isCompleted()
                        && !t.getScheduledTime().isBefore(weekStart)
                        && !t.getScheduledTime().isAfter(weekEnd))
                .collect(Collectors.toList());
    }
}
```

- [ ] **Step 2: Update onDateChanged() and view switch methods to refresh completed view if showing**

Add at the end of `refreshTaskList()`:
```java
if (showingCompleted) {
    refreshCompletedView();
}
```

- [ ] **Step 3: Compile**

```bash
cd "C:\Users\20229\Desktop\todo" && mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/todo/controller/MainController.java
git commit -m "feat: add completed view toggle with date/week filtering"
```

---

### Task 9: Update ReminderService — assignee deadline scanning

**Files:**
- Modify: `src/main/java/com/todo/service/ReminderService.java`

- [ ] **Step 1: Add assignee deadline check in checkReminders()**

Add the inner loop inside `checkReminders()`, after the existing task-level reminder check. The current `checkReminders()` method body iterates tasks. Insert the assignee loop after the task-level `if` block:

```java
private void checkReminders() {
    try {
        LocalDateTime now = LocalDateTime.now();
        boolean changed = false;
        List<Task> snapshot;
        synchronized (allTasks) {
            snapshot = new ArrayList<>(allTasks);
        }
        for (Task task : snapshot) {
            if (!task.isReminderNotified()
                    && task.getReminderDateTime() != null
                    && !task.getReminderDateTime().isAfter(now)) {
                notifier.show(task);
                task.setReminderNotified(true);
                changed = true;
            }
            // Assignee deadline reminders (new)
            for (Assignee assignee : task.getAssignees()) {
                if (assignee.getDeadline() != null
                        && !assignee.isReminderNotified()) {
                    LocalDateTime deadlineTime = LocalDateTime.of(assignee.getDeadline(), java.time.LocalTime.of(9, 0));
                    if (!deadlineTime.isAfter(now)) {
                        notifier.show(task, assignee);
                        assignee.setReminderNotified(true);
                        changed = true;
                    }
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
```

- [ ] **Step 2: Add import**

Add at top:
```java
import com.todo.model.Assignee;
```

- [ ] **Step 3: Compile**

```bash
cd "C:\Users\20229\Desktop\todo" && mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/todo/service/ReminderService.java
git commit -m "feat: scan assignee deadlines in reminder poller"
```

---

### Task 10: Update NotificationHelper — add assignee notification overload

**Files:**
- Modify: `src/main/java/com/todo/service/NotificationHelper.java`

- [ ] **Step 1: Add overloaded show() method**

Add after the existing `show(Task task)` method, before `loadTrayImage()`:

```java
public void show(Task task, Assignee assignee) {
    String content = "任务「" + task.getTitle() + "」\n"
            + "责任人「" + assignee.getName() + "」的截止日期已到\n"
            + "负责事项: " + assignee.getResponsibility();

    if (trayIcon != null) {
        trayIcon.displayMessage("责任人提醒", content, TrayIcon.MessageType.INFO);
    }

    Platform.runLater(() -> {
        Alert alert = new Alert(AlertType.INFORMATION);
        alert.setTitle("责任人提醒");
        alert.setHeaderText(task.getTitle());
        alert.setContentText(content);
        alert.show();
    });
}
```

- [ ] **Step 2: Add import**

Add at top:
```java
import com.todo.model.Assignee;
```

- [ ] **Step 3: Compile**

```bash
cd "C:\Users\20229\Desktop\todo" && mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/todo/service/NotificationHelper.java
git commit -m "feat: add assignee deadline notification overload"
```

---

### Task 11: Build and verify

**Files:** None (verification only)

- [ ] **Step 1: Full build**

```bash
cd "C:\Users\20229\Desktop\todo" && mvn clean package -q
```
Expected: BUILD SUCCESS, `todo-app.jar` generated in `target/`

- [ ] **Step 2: Smoke test with existing data**

```bash
cd "C:\Users\20229\Desktop\todo" && java -jar target/todo-app.jar
```
Verify:
  - App launches without errors
  - Existing tasks appear in list
  - Detail panel shows TabPane with two tabs
  - Priority ComboBox shows colored badges
  - Switch to "责任人" tab, add a row
  - Save, select another task, come back — assignee persisted
  - Drag a task to reorder it
  - Toggle "已完成项目" view
  - Mark a task complete via checkbox — verify it appears in completed view
  - Close app, restart — verify all changes persisted

- [ ] **Step 3: Test validation**

  - Try saving with empty title → WARNING alert
  - Try setting deadline before scheduled date → WARNING alert

- [ ] **Step 4: Commit (if any final tweaks were made)**

```bash
git status
```
