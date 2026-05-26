package com.todo.controller;

import com.todo.model.Assignee;
import com.todo.model.Task;
import com.todo.service.NotificationHelper;
import com.todo.service.ReminderService;
import com.todo.storage.TaskStorage;
import com.todo.sync.SyncService;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.Cursor;
import javafx.scene.control.*;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.geometry.Pos;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.net.URL;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class MainController implements Initializable {

    private enum ViewMode { DAILY, WEEKLY }

    @FXML private Button dailyViewBtn;
    @FXML private Button weeklyViewBtn;
    @FXML private DatePicker datePicker;
    @FXML private Label viewInfoLabel;
    @FXML private ListView<Task> taskListView;
    @FXML private TextField newTaskInput;
    @FXML private VBox detailPanel;
    @FXML private TextField detailTitle;
    @FXML private DatePicker detailScheduledTime;
    @FXML private DatePicker detailDeadlineDate;
    @FXML private ComboBox<Integer> detailDeadlineHour;
    @FXML private ComboBox<Integer> detailDeadlineMinute;
    @FXML private TextArea detailNotes;
    @FXML private DatePicker reminderDatePicker;
    @FXML private ComboBox<Integer> reminderHourCombo;
    @FXML private ComboBox<Integer> reminderMinuteCombo;
    @FXML private ComboBox<String> priorityCombo;
    @FXML private TabPane detailTabPane;
    @FXML private TableView<Assignee> assigneeTableView;
    @FXML private TextField assigneeNameField;
    @FXML private TextField assigneeRespField;
    @FXML private DatePicker assigneeDeadlineDatePicker;
    @FXML private ComboBox<Integer> assigneeDeadlineHourCombo;
    @FXML private ComboBox<Integer> assigneeDeadlineMinuteCombo;
    @FXML private Button completedViewBtn;
    @FXML private TableView<Task> completedTableView;
    @FXML private VBox taskListContainer;
    @FXML private VBox completedListContainer;
    @FXML private Label taskListLabel;
    @FXML private Button syncSettingsBtn;
    @FXML private Button syncCommitBtn;
    @FXML private Button syncPushBtn;
    @FXML private Button syncPullBtn;
    @FXML private Button abandonedViewBtn;
    @FXML private VBox abandonedListContainer;
    @FXML private TableView<Task> abandonedTableView;
    @FXML private TextArea abandonReasonField;
    @FXML private VBox recoveryEditor;
    @FXML private Label recoveryTaskLabel;
    @FXML private Label recoveryScheduledLabel;
    @FXML private DatePicker recoveryDeadlineDate;
    @FXML private ComboBox<Integer> recoveryDeadlineHour;
    @FXML private ComboBox<Integer> recoveryDeadlineMinute;
    @FXML private HBox allTasksHeader;
    @FXML private Label allTasksCountLabel;
    @FXML private VBox overdueCard;
    @FXML private HBox overdueHeader;
    @FXML private Label overdueCountLabel;
    @FXML private Button overdueToggleBtn;
    @FXML private ListView<Task> overdueListView;

    private TaskStorage storage;
    private List<Task> allTasks;
    private Task selectedTask;
    private ViewMode currentView = ViewMode.DAILY;
    private ReminderService reminderService;
    private NotificationHelper notifier;
    private boolean showingCompleted = false;
    private boolean showingAbandoned = false;
    private Task recoveringTask;
    private Task recoveredTask;
    private boolean showOverdueSection = true;

    // Assignee table columns (fields so cell click handler can access them)
    private TableColumn<Assignee, String> nameCol;
    private TableColumn<Assignee, String> respCol;
    private TableColumn<Assignee, LocalDateTime> deadlineCol;
    private TableColumn<Assignee, Boolean> completedCol;
    private TableColumn<Assignee, Void> deleteCol;

    // Shared detail area components
    private HBox detailContainer;
    private TextArea detailArea;
    private Button saveDetailBtn;
    private final int[] activeRow = {-1};
    private final TableColumn[] activeCol = new TableColumn[]{null};
    private final Assignee[] editingAssignee = {null};
    private final String[] editingField = {null};

    private static final String ACTIVE_BTN_STYLE = "-fx-background-color: #0066cc; -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 400; -fx-background-radius: 20; -fx-padding: 8 18;";
    private static final String INACTIVE_BTN_STYLE = "-fx-background-color: transparent; -fx-text-fill: #0066cc; -fx-font-size: 14px; -fx-font-weight: 400; -fx-border-color: #0066cc; -fx-border-radius: 20; -fx-background-radius: 20; -fx-padding: 8 18;";

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        storage = new TaskStorage();
        allTasks = storage.load();
        datePicker.setValue(LocalDate.now());

        taskListView.setCellFactory(listView -> new TaskCell());
        taskListView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            showTaskDetail(newVal);
        });

        overdueListView.setCellFactory(listView -> new TaskCell());
        overdueListView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            showTaskDetail(newVal);
        });

        updateViewStyle();
        initializeReminderControls();
        refreshTaskList();

        priorityCombo.getItems().addAll(null, "高", "中", "低");
        priorityCombo.setCellFactory(listView -> {
            listView.setStyle("-fx-background-radius: 8; -fx-border-radius: 8; -fx-background-color: #ffffff; -fx-border-color: #e0e0e0; -fx-padding: 4;");
            return new PriorityCell();
        });
        priorityCombo.setButtonCell(new PriorityCell());

        initializeAssigneeTable();
        initializeCompletedTable();
        initializeAbandonedTable();

        syncCommitBtn.setTooltip(new Tooltip("本地保存并提交"));
        syncPushBtn.setTooltip(new Tooltip("推送到远程仓库"));
        syncPullBtn.setTooltip(new Tooltip("从远程仓库拉取"));

        SyncService.init(status -> {});
    }

    // ===== 视图切换 =====

    @FXML
    private void switchToDailyView() {
        currentView = ViewMode.DAILY;
        updateViewStyle();
        refreshTaskList();
    }

    @FXML
    private void switchToWeeklyView() {
        currentView = ViewMode.WEEKLY;
        updateViewStyle();
        refreshTaskList();
    }

    @FXML
    private void onDateChanged() {
        refreshTaskList();
    }

    private void updateViewStyle() {
        if (currentView == ViewMode.DAILY) {
            dailyViewBtn.setStyle(ACTIVE_BTN_STYLE);
            weeklyViewBtn.setStyle(INACTIVE_BTN_STYLE);
            viewInfoLabel.setText("当前：每日视图");
        } else {
            weeklyViewBtn.setStyle(ACTIVE_BTN_STYLE);
            dailyViewBtn.setStyle(INACTIVE_BTN_STYLE);
            LocalDate date = datePicker.getValue();
            LocalDate weekStart = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            LocalDate weekEnd = weekStart.plusDays(6);
            viewInfoLabel.setText(String.format("当前：每周视图\n%s ~ %s", weekStart, weekEnd));
        }
    }

    // ===== 任务过滤与刷新 =====

    private void refreshTaskList() {
        Task previouslySelected = taskListView.getSelectionModel().getSelectedItem();
        List<Task> filtered = filterTasks();
        List<Task> overdueTasks = allTasks.stream()
                .filter(t -> !t.isAbandoned() && !t.isCompleted())
                .filter(t -> isTaskOverdue(t) || hasAssigneeOverdue(t))
                .collect(Collectors.toList());
        long overdueCount = overdueTasks.size();

        if (overdueCount > 0) {
            overdueCountLabel.setText("⏰ 已超时 (" + overdueCount + ")");
            overdueToggleBtn.setText(showOverdueSection ? "▲ 隐藏" : "▼ 显示");
            overdueToggleBtn.setStyle(showOverdueSection
                    ? "-fx-background-color: transparent; -fx-text-fill: #7a7a7a; -fx-font-size: 12px;"
                    : "-fx-background-color: #0066cc; -fx-text-fill: white; -fx-font-size: 12px; -fx-background-radius: 20; -fx-padding: 4 14;");
            overdueCard.setVisible(true);
            overdueCard.setManaged(true);
            if (showOverdueSection) {
                overdueListView.getItems().setAll(overdueTasks);
                overdueListView.setVisible(true);
                overdueListView.setManaged(true);
            } else {
                overdueListView.getItems().clear();
                overdueListView.setVisible(false);
                overdueListView.setManaged(false);
            }
        } else {
            overdueCard.setVisible(false);
            overdueCard.setManaged(false);
        }
        taskListView.getItems().setAll(filtered);
        long pendingCount = filtered.stream().filter(t -> !t.isCompleted()).count();
        allTasksCountLabel.setText("📋 全部任务 (" + pendingCount + ")");
        overdueListView.refresh();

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

    private List<Task> filterTasks() {
        LocalDate date = datePicker.getValue();
        if (currentView == ViewMode.DAILY) {
            return allTasks.stream()
                    .filter(t -> !t.isAbandoned() && t.getScheduledTime().equals(date))
                    .collect(Collectors.toList());
        } else {
            LocalDate weekStart = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            LocalDate weekEnd = weekStart.plusDays(6);
            return allTasks.stream()
                    .filter(t -> !t.isAbandoned()
                            && !t.getScheduledTime().isBefore(weekStart)
                            && !t.getScheduledTime().isAfter(weekEnd))
                    .collect(Collectors.toList());
        }
    }

    private Integer parseIntSafe(String s) {
        if (s == null || s.trim().isEmpty()) return null;
        try { return Integer.parseInt(s.trim()); }
        catch (NumberFormatException e) { return null; }
    }

    private boolean isTaskOverdue(Task task) {
        return task.getDeadline() != null
                && task.getDeadline().isBefore(LocalDateTime.now())
                && !task.isCompleted();
    }

    private boolean hasAssigneeOverdue(Task task) {
        return task.getAssignees().stream().anyMatch(a ->
                a.getDeadline() != null
                        && a.getDeadline().isBefore(LocalDateTime.now())
                        && !a.isCompleted());
    }

    // ===== 任务 CRUD =====

    @FXML
    private void addTask() {
        String title = newTaskInput.getText().trim();
        if (title.isEmpty()) {
            return;
        }
        Task task = new Task(title);
        task.setScheduledTime(datePicker.getValue());
        allTasks.add(task);
        storage.save(allTasks);
        newTaskInput.clear();
        refreshTaskList();
        taskListView.getSelectionModel().select(task);
    }

    @FXML
    private void saveTaskDetail() {
        if (selectedTask == null) return;

        String title = detailTitle.getText().trim();
        if (title.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("校验失败");
            alert.setHeaderText("标题不能为空");
            alert.show();
            return;
        }

        LocalDate scheduled = detailScheduledTime.getValue();
        LocalDate deadlineDate = detailDeadlineDate.getValue();
        if (deadlineDate == null) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("校验失败");
            alert.setHeaderText("截止日期不能为空");
            alert.show();
            return;
        }
        Integer dlHour = parseIntSafe(deadlineHourField.getText());
        Integer dlMin = parseIntSafe(deadlineMinuteField.getText());
        if (dlHour == null || dlMin == null) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("校验失败");
            alert.setHeaderText("截止时间不能为空");
            alert.show();
            return;
        }
        LocalDateTime deadline = LocalDateTime.of(deadlineDate, LocalTime.of(dlHour, dlMin));
        if (scheduled != null && deadline.toLocalDate().isBefore(scheduled)) {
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
        Integer reminderHour = parseIntSafe(reminderHourField.getText());
        Integer reminderMinute = parseIntSafe(reminderMinuteField.getText());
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

        if (selectedTask == recoveredTask) recoveredTask = null;
        storage.save(allTasks);
        refreshTaskList();
    }

    @FXML
    private void addAssignee() {
        if (selectedTask == null) return;
        String name = assigneeNameField.getText().trim();
        if (name.isEmpty()) return;
        Assignee a = new Assignee();
        a.setName(name);
        a.setResponsibility(assigneeRespField.getText().trim());
        LocalDate d = assigneeDeadlineDatePicker.getValue();
        Integer h = parseIntSafe(assigneeDeadlineHourField.getText());
        Integer m = parseIntSafe(assigneeDeadlineMinuteField.getText());
        if (d != null && h != null && m != null) {
            a.setDeadline(LocalDateTime.of(d, LocalTime.of(h, m)));
        }
        selectedTask.getAssignees().add(a);
        refreshAssigneeTable();
        assigneeNameField.clear();
        assigneeRespField.clear();
        assigneeDeadlineDatePicker.setValue(null);
        assigneeDeadlineHourField.setText("00");
        assigneeDeadlineMinuteField.setText("00");
    }

    @FXML
    private void deleteTask() {
        if (selectedTask == null) return;
        allTasks.remove(selectedTask);
        storage.save(allTasks);
        selectedTask = null;
        refreshTaskList();
    }

    // ===== 详情面板 =====

    private void showTaskDetail(Task task) {
        this.selectedTask = task;
        if (task == null) {
            clearDetailPanel();
            return;
        }
        detailTitle.setText(task.getTitle());
        detailScheduledTime.setValue(task.getScheduledTime());
        if (task.getDeadline() != null) {
            detailDeadlineDate.setValue(task.getDeadline().toLocalDate());
            deadlineHourField.setText(String.format("%02d", task.getDeadline().getHour()));
            deadlineMinuteField.setText(String.format("%02d", task.getDeadline().getMinute()));
        } else {
            detailDeadlineDate.setValue(null);
            deadlineHourField.setText("00");
            deadlineMinuteField.setText("00");
        }
        detailNotes.setText(task.getNotes());
        abandonReasonField.setText(task.getAbandonReason() != null ? task.getAbandonReason() : "");

        priorityCombo.setValue(task.getPriority());
        refreshAssigneeTable();

        LocalDateTime reminder = task.getReminderDateTime();
        if (reminder != null) {
            reminderDatePicker.setValue(reminder.toLocalDate());
            reminderHourField.setText(String.format("%02d", reminder.getHour()));
            reminderMinuteField.setText(String.format("%02d", reminder.getMinute()));
        } else {
            reminderDatePicker.setValue(null);
            reminderHourField.setText("00");
            reminderMinuteField.setText("00");
        }
    }

    private void clearDetailPanel() {
        selectedTask = null;
        detailTitle.clear();
        detailScheduledTime.setValue(null);
        detailDeadlineDate.setValue(null);
        deadlineHourField.setText("00");
        deadlineMinuteField.setText("00");
        detailNotes.clear();
        reminderDatePicker.setValue(null);
        reminderHourField.setText("00");
        reminderMinuteField.setText("00");
        priorityCombo.setValue(null);
        assigneeTableView.setItems(FXCollections.observableArrayList());
    }

    // ===== 提醒控件 =====

    // Stepper TextFields (replace ComboBoxes)
    private TextField reminderHourField;
    private TextField reminderMinuteField;
    private TextField assigneeDeadlineHourField;
    private TextField assigneeDeadlineMinuteField;
    private TextField recoveryDeadlineHourField;
    private TextField recoveryDeadlineMinuteField;
    private TextField deadlineHourField;
    private TextField deadlineMinuteField;

    private void initializeReminderControls() {
        reminderHourField = replaceWithStepper(reminderHourCombo, 0, 23);
        reminderMinuteField = replaceWithStepper(reminderMinuteCombo, 0, 59);
        assigneeDeadlineHourField = replaceWithStepper(assigneeDeadlineHourCombo, 0, 23);
        assigneeDeadlineMinuteField = replaceWithStepper(assigneeDeadlineMinuteCombo, 0, 59);
        recoveryDeadlineHourField = replaceWithStepper(recoveryDeadlineHour, 0, 23);
        recoveryDeadlineMinuteField = replaceWithStepper(recoveryDeadlineMinute, 0, 59);
        deadlineHourField = replaceWithStepper(detailDeadlineHour, 0, 23);
        deadlineMinuteField = replaceWithStepper(detailDeadlineMinute, 0, 59);
    }

    private TextField replaceWithStepper(ComboBox<Integer> combo, int min, int max) {
        TextField tf = new TextField();
        tf.setPrefWidth(40);
        tf.setStyle("-fx-font-size: 14px; -fx-font-weight: 600; -fx-alignment: center; -fx-background-radius: 8; -fx-padding: 3 0; -fx-background-color: #f5f5f7; -fx-border-color: transparent;");
        tf.setText(String.format("%02d", min));
        tf.setTextFormatter(new javafx.scene.control.TextFormatter<>(change -> {
            String newText = change.getControlNewText();
            if (newText.isEmpty()) return change;
            try {
                int val = Integer.parseInt(newText);
                if (val >= min && val <= max) return change;
            } catch (NumberFormatException ignored) {}
            return null;
        }));

        Button minus = new Button("−");
        minus.setStyle("-fx-background-color: #e0e0e0; -fx-text-fill: #1d1d1f; -fx-font-size: 14px; -fx-font-weight: 600; -fx-background-radius: 12; -fx-min-width: 24; -fx-min-height: 24; -fx-max-width: 24; -fx-max-height: 24; -fx-padding: 0;");
        minus.setOnAction(e -> {
            try {
                int v = Integer.parseInt(tf.getText());
                v = v <= min ? max : v - 1;
                tf.setText(String.format("%02d", v));
            } catch (NumberFormatException ignored) {}
        });

        Button plus = new Button("+");
        plus.setStyle("-fx-background-color: #e0e0e0; -fx-text-fill: #1d1d1f; -fx-font-size: 14px; -fx-font-weight: 600; -fx-background-radius: 12; -fx-min-width: 24; -fx-min-height: 24; -fx-max-width: 24; -fx-max-height: 24; -fx-padding: 0;");
        plus.setOnAction(e -> {
            try {
                int v = Integer.parseInt(tf.getText());
                v = v >= max ? min : v + 1;
                tf.setText(String.format("%02d", v));
            } catch (NumberFormatException ignored) {}
        });

        HBox stepper = new HBox(1, minus, tf, plus);
        stepper.setAlignment(Pos.CENTER);
        stepper.setMinHeight(30);
        stepper.setMaxHeight(30);
        stepper.setStyle("-fx-background-color: #f5f5f7; -fx-background-radius: 8; -fx-padding: 2 4;");

        javafx.scene.Node parent = combo.getParent();
        if (parent instanceof javafx.scene.layout.Pane) {
            javafx.scene.layout.Pane pane = (javafx.scene.layout.Pane) parent;
            int idx = pane.getChildren().indexOf(combo);
            pane.getChildren().set(idx, stepper);
        }
        return tf;
    }

    public void setNotificationHelper(NotificationHelper notifier) {
        this.notifier = notifier;
        this.reminderService = new ReminderService(storage, allTasks, notifier);
        this.reminderService.start();
    }

    @FXML
    private void openSyncDialog() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/sync-dialog.fxml"));
            Parent root = loader.load();
            SyncDialogController ctrl = loader.getController();
            ctrl.setOnDataReload(this::reloadFromSync);
            Stage stage = new Stage();
            stage.setTitle("Git 同步设置");
            stage.setScene(new Scene(root));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void reloadFromSync() {
        allTasks = storage.load();
        refreshTaskList();
    }

    @FXML
    private void doLocalCommit() {
        storage.save(allTasks);
        try { com.todo.sync.SyncService.onDataChanged(); } catch (Exception ignored) {}
        syncSettingsBtn.setText("已提交");
        syncSettingsBtn.setStyle("-fx-background-color: #0066cc; -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 400; -fx-background-radius: 20; -fx-padding: 8 18;");
        new Thread(() -> {
            try { Thread.sleep(2000); } catch (Exception ignored) {}
            javafx.application.Platform.runLater(() -> {
                syncSettingsBtn.setText("同步设置");
                syncSettingsBtn.setStyle("-fx-background-color: #f5f5f7; -fx-text-fill: #1d1d1f; -fx-font-size: 14px; -fx-font-weight: 400; -fx-border-color: #e0e0e0; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 8 18;");
            });
        }).start();
    }

    @FXML
    private void doQuickPush() {
        syncPushBtn.setDisable(true);
        String result = com.todo.sync.SyncService.push();
        syncPushBtn.setDisable(false);
        showSyncResult("推送", result);
    }

    @FXML
    private void doQuickPull() {
        syncPullBtn.setDisable(true);
        String result = com.todo.sync.SyncService.pull();
        syncPullBtn.setDisable(false);
        if (result.startsWith("拉取成功")) {
            reloadFromSync();
        }
        showSyncResult("拉取", result);
    }

    private void showSyncResult(String action, String result) {
        boolean ok = result.contains("成功");
        Alert.AlertType type = ok ? Alert.AlertType.INFORMATION : Alert.AlertType.ERROR;
        Alert alert = new Alert(type);
        alert.setTitle(action);
        alert.setHeaderText(ok ? action + "成功 ✓" : action + "失败 ✗");
        alert.setContentText(result);
        alert.show();
    }

    public void shutdown() {
        if (reminderService != null) {
            reminderService.shutdown();
        }
        if (notifier != null) {
            notifier.removeTray();
        }
    }

    // ===== 已完成视图 =====

    @FXML
    private void toggleCompletedView() {
        showingCompleted = !showingCompleted;
        showingAbandoned = false;
        if (showingCompleted) {
            taskListContainer.setVisible(false);
            completedListContainer.setVisible(true);
            abandonedListContainer.setVisible(false);
            completedViewBtn.setText("返回任务");
            completedViewBtn.setStyle("-fx-background-color: #0066cc; -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 400; -fx-background-radius: 8; -fx-padding: 8 18;");
            abandonedViewBtn.setText("废弃任务");
            abandonedViewBtn.setStyle("-fx-background-color: #f0ad4e; -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 400; -fx-background-radius: 8; -fx-padding: 8 18;");
            refreshCompletedView();
        } else {
            taskListContainer.setVisible(true);
            completedListContainer.setVisible(false);
            completedViewBtn.setText("已完成项目");
            completedViewBtn.setStyle("-fx-background-color: #5cb85c; -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 400; -fx-background-radius: 8; -fx-padding: 8 18;");
        }
    }

    @FXML
    private void toggleAbandonedView() {
        showingAbandoned = !showingAbandoned;
        showingCompleted = false;
        if (showingAbandoned) {
            taskListContainer.setVisible(false);
            completedListContainer.setVisible(false);
            abandonedListContainer.setVisible(true);
            completedViewBtn.setText("已完成项目");
            completedViewBtn.setStyle("-fx-background-color: #5cb85c; -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 400; -fx-background-radius: 8; -fx-padding: 8 18;");
            abandonedViewBtn.setText("返回任务");
            abandonedViewBtn.setStyle("-fx-background-color: #0066cc; -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 400; -fx-background-radius: 8; -fx-padding: 8 18;");
            refreshAbandonedView();
        } else {
            taskListContainer.setVisible(true);
            abandonedListContainer.setVisible(false);
            abandonedViewBtn.setText("废弃任务");
            abandonedViewBtn.setStyle("-fx-background-color: #f0ad4e; -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 400; -fx-background-radius: 8; -fx-padding: 8 18;");
        }
    }

    @FXML
    private void toggleOverdueSection() {
        showOverdueSection = !showOverdueSection;
        refreshTaskList();
    }

    private void refreshCompletedView() {
        List<Task> completed = filterCompletedTasks();
        completedTableView.setItems(FXCollections.observableArrayList(completed));
    }

    private List<Task> filterCompletedTasks() {
        LocalDate date = datePicker.getValue();
        if (currentView == ViewMode.DAILY) {
            return allTasks.stream()
                    .filter(t -> !t.isAbandoned() && t.isCompleted() && t.getScheduledTime().equals(date))
                    .collect(Collectors.toList());
        } else {
            LocalDate weekStart = date.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
            LocalDate weekEnd = weekStart.plusDays(6);
            return allTasks.stream()
                    .filter(t -> !t.isAbandoned() && t.isCompleted()
                            && !t.getScheduledTime().isBefore(weekStart)
                            && !t.getScheduledTime().isAfter(weekEnd))
                    .collect(Collectors.toList());
        }
    }

    private void refreshAbandonedView() {
        List<Task> abandoned = allTasks.stream()
                .filter(Task::isAbandoned)
                .collect(Collectors.toList());
        abandonedTableView.setItems(FXCollections.observableArrayList(abandoned));
    }

    @FXML
    private void doAbandon() {
        if (selectedTask == null) return;
        String reason = abandonReasonField.getText().trim();
        if (reason.isEmpty()) {
            Alert warn = new Alert(Alert.AlertType.WARNING);
            warn.setTitle("无法废弃");
            warn.setHeaderText("请填写废弃原因");
            warn.show();
            return;
        }
        selectedTask.setAbandoned(true);
        selectedTask.setAbandonReason(reason);
        storage.save(allTasks);
        clearDetailPanel();
        refreshTaskList();
    }

    @FXML
    private void doRecover() {
        Task task = abandonedTableView.getSelectionModel().getSelectedItem();
        if (task == null || !task.isAbandoned()) return;

        recoveringTask = task;
        recoveryTaskLabel.setText("正在恢复: " + task.getTitle());
        recoveryScheduledLabel.setText(LocalDate.now().toString() + "（今天）");
        LocalDateTime defaultDeadline = LocalDateTime.now().plusHours(6);
        recoveryDeadlineDate.setValue(defaultDeadline.toLocalDate());
        recoveryDeadlineHourField.setText(String.format("%02d", defaultDeadline.getHour()));
        recoveryDeadlineMinuteField.setText(String.format("%02d", defaultDeadline.getMinute()));
        recoveryEditor.setVisible(true);
        recoveryEditor.setManaged(true);
        abandonedTableView.refresh();
    }

    @FXML
    private void confirmRecovery() {
        if (recoveringTask == null) return;
        if (recoveryDeadlineDate.getValue() == null
                || recoveryDeadlineHourField.getText().isEmpty()
                || recoveryDeadlineMinuteField.getText().isEmpty()) {
            Alert warn = new Alert(Alert.AlertType.WARNING);
            warn.setTitle("无法恢复");
            warn.setHeaderText("请设置截止日期（必须精确到分钟）");
            warn.show();
            return;
        }
        recoveringTask.setAbandoned(false);
        recoveringTask.setAbandonReason("");
        recoveringTask.setCompleted(false);
        recoveringTask.setScheduledTime(LocalDate.now());
        recoveringTask.setDeadline(LocalDateTime.of(
                recoveryDeadlineDate.getValue(),
                LocalTime.of(Integer.parseInt(recoveryDeadlineHourField.getText()),
                        Integer.parseInt(recoveryDeadlineMinuteField.getText()))));
        recoveringTask.setReminderDateTime(LocalDateTime.of(
                recoveryDeadlineDate.getValue(),
                LocalTime.of(Integer.parseInt(recoveryDeadlineHourField.getText()),
                        Integer.parseInt(recoveryDeadlineMinuteField.getText()))));
        recoveringTask.setReminderNotified(false);
        LocalDateTime assigneeDeadline = LocalDateTime.of(
                recoveryDeadlineDate.getValue(),
                LocalTime.of(Integer.parseInt(recoveryDeadlineHourField.getText()),
                        Integer.parseInt(recoveryDeadlineMinuteField.getText())));
        for (Assignee a : recoveringTask.getAssignees()) {
            a.setDeadline(assigneeDeadline);
            a.setCompleted(false);
            a.setReminderNotified(false);
        }
        storage.save(allTasks);
        recoveredTask = recoveringTask;
        recoveringTask = null;
        recoveryEditor.setVisible(false);
        recoveryEditor.setManaged(false);
        abandonedTableView.refresh();
        refreshAbandonedView();
        refreshTaskList();
    }

    @FXML
    private void cancelRecovery() {
        recoveringTask = null;
        recoveryEditor.setVisible(false);
        recoveryEditor.setManaged(false);
        abandonedTableView.refresh();
    }

    private void initializeAbandonedTable() {
        TableColumn<Task, String> titleCol = new TableColumn<>("标题");
        titleCol.setCellValueFactory(new PropertyValueFactory<>("title"));
        titleCol.setPrefWidth(150);

        TableColumn<Task, LocalDate> dateCol = new TableColumn<>("安排日期");
        dateCol.setCellValueFactory(new PropertyValueFactory<>("scheduledTime"));
        dateCol.setPrefWidth(90);

        TableColumn<Task, String> priorityCol = new TableColumn<>("等级");
        priorityCol.setCellValueFactory(new PropertyValueFactory<>("priority"));
        priorityCol.setPrefWidth(50);

        TableColumn<Task, String> reasonCol = new TableColumn<>("废弃原因");
        reasonCol.setCellValueFactory(new PropertyValueFactory<>("abandonReason"));
        reasonCol.setPrefWidth(150);

        TableColumn<Task, Void> recoverCol = new TableColumn<>("操作");
        recoverCol.setCellFactory(col -> new javafx.scene.control.TableCell<>() {
            private final Button btn = new Button("恢复");
            {
                btn.setStyle("-fx-background-color: #5cb85c; -fx-text-fill: white; -fx-font-size: 11px;");
                btn.setOnAction(e -> doRecover());
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });
        recoverCol.setPrefWidth(60);

        abandonedTableView.getColumns().addAll(titleCol, dateCol, priorityCol, reasonCol, recoverCol);
        abandonedTableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        abandonedTableView.setRowFactory(tv -> {
            TableRow<Task> row = new TableRow<>();
            row.itemProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal != null && newVal == recoveringTask) {
                    row.setStyle("-fx-background-color: #ffcc80; -fx-border-color: #ff9800; -fx-border-width: 1;");
                } else {
                    row.setStyle("");
                }
            });
            return row;
        });

        abandonedTableView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                showTaskDetail(newVal);
            }
        });
    }

    // ===== 自定义 ListCell =====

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

            taskOverdueBadge.setStyle("-fx-background-color: #d9534f; -fx-text-fill: white; -fx-padding: 2 8; -fx-background-radius: 11; -fx-font-size: 11px;");
            taskOverdueBadge.setCursor(javafx.scene.Cursor.HAND);
            taskOverdueBadge.setOnMouseClicked(e -> {
                Task task = getItem();
                if (task != null) {
                    taskListView.getSelectionModel().select(task);
                    detailTabPane.getSelectionModel().select(0);
                }
                e.consume();
            });

            assigneeOverdueBadge.setStyle("-fx-background-color: #f0ad4e; -fx-text-fill: white; -fx-padding: 2 8; -fx-background-radius: 11; -fx-font-size: 11px;");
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
                    boolean nowChecked = checkBox.isSelected();
                    if (nowChecked && !task.isCompleted()) {
                        boolean hasUncompleted = task.getAssignees().stream()
                                .anyMatch(a -> !a.isCompleted());
                        if (hasUncompleted) {
                            checkBox.setSelected(false);
                            Alert warn = new Alert(Alert.AlertType.WARNING);
                            warn.setTitle("无法完成");
                            warn.setHeaderText("该任务仍有未完成的责任人");
                            warn.setContentText("请先将所有责任人标记为完成，再完成该任务。");
                            warn.show();
                            return;
                        }
                    }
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
                            priorityBadge.setStyle("-fx-background-color: #d9534f; -fx-text-fill: white; -fx-padding: 2 8; -fx-background-radius: 11; -fx-font-size: 11px;");
                            break;
                        case "中":
                            priorityBadge.setStyle("-fx-background-color: #f0ad4e; -fx-text-fill: white; -fx-padding: 2 8; -fx-background-radius: 11; -fx-font-size: 11px;");
                            break;
                        case "低":
                            priorityBadge.setStyle("-fx-background-color: #0066cc; -fx-text-fill: white; -fx-padding: 2 8; -fx-background-radius: 11; -fx-font-size: 11px;");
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
                    setStyle("-fx-border-color: transparent transparent transparent #d9534f; -fx-border-width: 0 0 0 3;"
                            + (task == recoveredTask ? "-fx-background-color: #ffe0b2;" : ""));
                } else if (assigneeOd) {
                    setStyle("-fx-border-color: transparent transparent transparent #f0ad4e; -fx-border-width: 0 0 0 3;"
                            + (task == recoveredTask ? "-fx-background-color: #ffe0b2;" : ""));
                } else if (task == recoveredTask) {
                    setStyle("-fx-background-color: #ffcc80; -fx-border-color: #ff9800; -fx-border-width: 1; -fx-border-radius: 3;");
                } else {
                    setStyle("");
                }

                setGraphic(hbox);
            }
        }
    }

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
                    case "高": setStyle("-fx-background-color: #d9534f; -fx-text-fill: white; -fx-background-radius: 6; -fx-padding: 2 8;"); break;
                    case "中": setStyle("-fx-background-color: #f0ad4e; -fx-text-fill: white; -fx-background-radius: 6; -fx-padding: 2 8;"); break;
                    case "低": setStyle("-fx-background-color: #0066cc; -fx-text-fill: white; -fx-background-radius: 6; -fx-padding: 2 8;"); break;
                    default: setStyle(""); break;
                }
            }
        }
    }

    private void initializeAssigneeTable() {
        nameCol = new TableColumn<>("姓名");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        nameCol.setCellFactory(col -> {
            TableCell<Assignee, String> cell = new TableCell<>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? null : item);
                    setAlignment(Pos.CENTER);
                    updateCellStyle(this, empty);
                }
            };
            cell.setOnMouseClicked(e -> onAssigneeCellClick(cell));
            return cell;
        });
        nameCol.setPrefWidth(60);

        respCol = new TableColumn<>("事项");
        respCol.setCellValueFactory(new PropertyValueFactory<>("responsibility"));
        respCol.setCellFactory(col -> {
            TableCell<Assignee, String> cell = new TableCell<>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? null : item);
                    setAlignment(Pos.CENTER);
                    updateCellStyle(this, empty);
                }
            };
            cell.setOnMouseClicked(e -> onAssigneeCellClick(cell));
            return cell;
        });

        deadlineCol = new TableColumn<>("截止");
        deadlineCol.setCellValueFactory(new PropertyValueFactory<>("deadline"));
        deadlineCol.setCellFactory(col -> {
            TableCell<Assignee, LocalDateTime> cell = new TableCell<>() {
                @Override
                protected void updateItem(LocalDateTime item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                    } else {
                        setText(item.toLocalDate().toString() + " "
                                + String.format("%02d:%02d", item.getHour(), item.getMinute()));
                    }
                    setAlignment(Pos.CENTER);
                    updateCellStyle(this, empty);
                }
            };
            cell.setOnMouseClicked(e -> onAssigneeCellClick(cell));
            return cell;
        });
        deadlineCol.setPrefWidth(120);

        completedCol = new TableColumn<>("是否完成");
        completedCol.setCellValueFactory(new PropertyValueFactory<>("completed"));
        completedCol.setCellFactory(col -> {
            TableCell<Assignee, Boolean> cell = new TableCell<>() {
                private final CheckBox cb = new CheckBox();
                {
                    cb.setOnAction(e -> {
                        Assignee a = getTableView().getItems().get(getIndex());
                        if (a != null) {
                            a.setCompleted(cb.isSelected());
                            if (!cb.isSelected() && selectedTask != null && selectedTask.isCompleted()) {
                                selectedTask.setCompleted(false);
                            }
                            assigneeTableView.refresh();
                            storage.save(allTasks);
                            refreshTaskList();
                        }
                    });
                }
                @Override
                protected void updateItem(Boolean item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) { setGraphic(null); }
                    else { cb.setSelected(item); setGraphic(cb); }
                    setAlignment(Pos.CENTER);
                }
            };
            return cell;
        });
        completedCol.setPrefWidth(75);

        deleteCol = new TableColumn<>("操作");
        deleteCol.setCellFactory(col -> {
            TableCell<Assignee, Void> cell = new TableCell<>() {
                private final Button btn = new Button("✕");
                {
                    btn.setStyle("-fx-background-color: transparent; -fx-text-fill: #d9534f; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 2 8;");
                    btn.setTooltip(new Tooltip("删除此责任人"));
                    btn.setOnAction(e -> {
                        Assignee a = getTableView().getItems().get(getIndex());
                        if (selectedTask != null) {
                            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                            confirm.setTitle("确认删除");
                            confirm.setHeaderText("确定要删除责任人「" + a.getName() + "」吗？");
                            confirm.showAndWait().ifPresent(response -> {
                                if (response == ButtonType.OK) {
                                    selectedTask.getAssignees().remove(a);
                                    refreshAssigneeTable();
                                }
                            });
                        }
                    });
                }
                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    setGraphic(empty ? null : btn);
                    setAlignment(Pos.CENTER);
                }
            };
            return cell;
        });
        deleteCol.setPrefWidth(50);

        assigneeTableView.getColumns().addAll(nameCol, respCol, deadlineCol, completedCol, deleteCol);
        assigneeTableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        // Clean editable detail area (TextArea styled without border, blue left bar)
        detailContainer = new HBox();
        Region leftBar = new Region();
        leftBar.setPrefWidth(3);
        leftBar.setMinWidth(3);
        leftBar.setStyle("-fx-background-color: #4a90d9;");
        detailArea = new TextArea();
        detailArea.setStyle("-fx-background-color: #f0f8ff; -fx-border-width: 0; -fx-font-size: 12px;");
        detailArea.setPrefHeight(125);
        detailArea.setWrapText(true);
        detailContainer.getChildren().addAll(leftBar, detailArea);
        HBox.setHgrow(detailArea, Priority.ALWAYS);
        detailContainer.setVisible(false);

        VBox assigneeVBox = (VBox) assigneeTableView.getParent();
        assigneeVBox.getChildren().add(1, detailContainer);

        // Reset edit state
        activeRow[0] = -1;
        activeCol[0] = null;
        editingAssignee[0] = null;
        editingField[0] = null;

        // Save button below the detail area
        saveDetailBtn = new Button("保存");
        saveDetailBtn.setStyle("-fx-background-color: #0066cc; -fx-text-fill: white; -fx-font-size: 12px; -fx-background-radius: 20; -fx-padding: 6 16;");
        saveDetailBtn.setVisible(false);
        saveDetailBtn.setOnAction(e -> {
            if (editingField[0] != null) {
                if (editingAssignee[0] != null) {
                    saveAssigneeField(editingAssignee[0], editingField[0], detailArea.getText());
                    refreshAssigneeTable();
                } else {
                    writeToInlineField(editingField[0], detailArea.getText());
                }
                hideDetailArea();
            }
        });
        assigneeVBox.getChildren().add(2, saveDetailBtn);

        // Mouse click on table → show clicked cell content
        // No table-level click handler — each cell handles its own click via onAssigneeCellClick

        // Click on inline add fields → also show in shared area
        assigneeNameField.focusedProperty().addListener((obs, old, focused) -> {
            if (focused) showInlineFieldInDetail("姓名", assigneeNameField.getText(), null);
        });
        assigneeRespField.focusedProperty().addListener((obs, old, focused) -> {
            if (focused) showInlineFieldInDetail("事项", assigneeRespField.getText(), null);
        });
        assigneeDeadlineDatePicker.focusedProperty().addListener((obs, old, focused) -> {
            if (focused) deadlineInlineToDetail();
        });
        assigneeDeadlineHourField.focusedProperty().addListener((obs, old, focused) -> {
            if (focused) deadlineInlineToDetail();
        });
        assigneeDeadlineMinuteField.focusedProperty().addListener((obs, old, focused) -> {
            if (focused) deadlineInlineToDetail();
        });

        // Periodic refresh to update overdue highlighting
        javafx.animation.Timeline overdueTimer = new javafx.animation.Timeline(new javafx.animation.KeyFrame(
                javafx.util.Duration.seconds(10),
                e -> assigneeTableView.refresh()
        ));
        overdueTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        overdueTimer.play();
    }

    private void hideDetailArea() {
        detailContainer.setVisible(false);
        saveDetailBtn.setVisible(false);
        clearInlineHighlight();
        activeRow[0] = -1;
        activeCol[0] = null;
        editingAssignee[0] = null;
        editingField[0] = null;
    }

    private void deadlineInlineToDetail() {
        LocalDate d = assigneeDeadlineDatePicker.getValue();
        Integer h = parseIntSafe(assigneeDeadlineHourField.getText());
        Integer m = parseIntSafe(assigneeDeadlineMinuteField.getText());
        String val = "";
        if (d != null && h != null && m != null) {
            val = LocalDateTime.of(d, LocalTime.of(h, m)).toString();
        }
        showInlineFieldInDetail("截止", val, null);
    }

    private void showInlineFieldInDetail(String label, String value, Assignee assignee) {
        // Only auto-save if switching from a table cell edit
        if (editingAssignee[0] != null && editingField[0] != null) {
            saveAssigneeField(editingAssignee[0], editingField[0], detailArea.getText());
            refreshAssigneeTable();
        }
        clearInlineHighlight();
        highlightInlineField(editingAssignee[0] == null ? label : null);
        detailArea.setText(value != null ? value : "");
        detailContainer.setVisible(true);
        saveDetailBtn.setVisible(true);
        activeRow[0] = -1;
        activeCol[0] = null;
        editingAssignee[0] = assignee;
        editingField[0] = label.equals("姓名") ? "name" : label.equals("事项") ? "responsibility" : "deadline";
    }

    private void highlightInlineField(String field) {
        String hStyle = "-fx-border-color: #4a90d9; -fx-border-width: 2;";
        if ("姓名".equals(field)) assigneeNameField.setStyle(hStyle);
        else if ("事项".equals(field)) assigneeRespField.setStyle(hStyle);
        else if ("截止".equals(field)) assigneeDeadlineDatePicker.setStyle(hStyle);
    }

    private void updateCellStyle(TableCell<Assignee, ?> cell, boolean empty) {
        if (empty) {
            cell.setStyle("");
            return;
        }
        int idx = cell.getIndex();
        if (idx < 0 || idx >= assigneeTableView.getItems().size()) {
            cell.setStyle("");
            return;
        }
        Assignee a = assigneeTableView.getItems().get(idx);
        boolean completed = a.isCompleted();
        boolean overdue = !completed && a.getDeadline() != null && a.getDeadline().isBefore(LocalDateTime.now());
        boolean active = idx == activeRow[0] && cell.getTableColumn() == activeCol[0];

        StringBuilder style = new StringBuilder();
        if (overdue) {
            style.append("-fx-background-color: #d9534f; -fx-text-fill: white;");
        } else if (completed) {
            style.append("-fx-background-color: #c8e6c9;");
        }
        if (active) {
            style.append("-fx-border-color: #4a90d9; -fx-border-width: 2;");
        }
        cell.setStyle(style.toString());
    }

    private void clearInlineHighlight() {
        assigneeNameField.setStyle("");
        assigneeRespField.setStyle("");
        assigneeDeadlineDatePicker.setStyle("");
    }

    private void onAssigneeCellClick(TableCell<Assignee, ?> cell) {
        clearInlineHighlight();
        int row = cell.getIndex();
        if (row < 0 || row >= assigneeTableView.getItems().size()) return;

        TableColumn<Assignee, ?> col = cell.getTableColumn();
        if (col == null || col == completedCol || col == deleteCol) return;

        Assignee item = assigneeTableView.getItems().get(row);
        if (item == null) return;

        // Auto-save previous edit
        if (editingField[0] != null) {
            if (editingAssignee[0] != null) {
                saveAssigneeField(editingAssignee[0], editingField[0], detailArea.getText());
                refreshAssigneeTable();
            } else {
                writeToInlineField(editingField[0], detailArea.getText());
            }
        }

        String value;
        String field;
        if (col == nameCol) {
            value = item.getName();
            field = "name";
        } else if (col == respCol) {
            value = item.getResponsibility();
            field = "responsibility";
        } else if (col == deadlineCol) {
            LocalDateTime dl = item.getDeadline();
            value = dl != null ? dl.toString() : "";
            field = "deadline";
        } else {
            return;
        }

        activeRow[0] = row;
        activeCol[0] = col;
        detailArea.setText(value);
        detailContainer.setVisible(true);
        saveDetailBtn.setVisible(true);
        editingAssignee[0] = item;
        editingField[0] = field;
    }

    private void writeToInlineField(String field, String value) {
        switch (field) {
            case "name":
                assigneeNameField.setText(value);
                break;
            case "responsibility":
                assigneeRespField.setText(value);
                break;
            case "deadline":
                if (value != null && !value.trim().isEmpty()) {
                    try {
                        LocalDateTime dt = LocalDateTime.parse(value.trim());
                        assigneeDeadlineDatePicker.setValue(dt.toLocalDate());
                        assigneeDeadlineHourField.setText(String.format("%02d", dt.getHour()));
                        assigneeDeadlineMinuteField.setText(String.format("%02d", dt.getMinute()));
                    } catch (Exception ignored) {
                    }
                } else {
                    assigneeDeadlineDatePicker.setValue(null);
                    assigneeDeadlineHourField.setText("00");
                    assigneeDeadlineMinuteField.setText("00");
                }
                break;
        }
    }

    private void saveAssigneeField(Assignee a, String field, String value) {
        if (a == null || field == null) return;
        switch (field) {
            case "name":
                a.setName(value.trim());
                break;
            case "responsibility":
                a.setResponsibility(value.trim());
                break;
            case "deadline":
                if (value != null && !value.trim().isEmpty()) {
                    try {
                        a.setDeadline(LocalDateTime.parse(value.trim()));
                    } catch (Exception ignored) {
                    }
                } else {
                    a.setDeadline(null);
                }
                break;
        }
    }

    private void refreshAssigneeTable() {
        if (selectedTask != null) {
            assigneeTableView.setItems(FXCollections.observableArrayList(selectedTask.getAssignees()));
        } else {
            assigneeTableView.setItems(FXCollections.observableArrayList());
        }
        assigneeTableView.refresh();
    }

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
        completedTableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        completedTableView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                showTaskDetail(newVal);
            }
        });
    }
}
