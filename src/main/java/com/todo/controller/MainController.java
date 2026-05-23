package com.todo.controller;

import com.todo.model.Task;
import com.todo.service.NotificationHelper;
import com.todo.service.ReminderService;
import com.todo.storage.TaskStorage;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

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
    @FXML private DatePicker detailDeadline;
    @FXML private TextArea detailNotes;
    @FXML private DatePicker reminderDatePicker;
    @FXML private ComboBox<Integer> reminderHourCombo;
    @FXML private ComboBox<Integer> reminderMinuteCombo;

    private TaskStorage storage;
    private List<Task> allTasks;
    private Task selectedTask;
    private ViewMode currentView = ViewMode.DAILY;
    private ReminderService reminderService;
    private NotificationHelper notifier;

    private static final String ACTIVE_BTN_STYLE = "-fx-background-color: #4a90d9; -fx-text-fill: white;";
    private static final String INACTIVE_BTN_STYLE = "";

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        storage = new TaskStorage();
        allTasks = storage.load();
        datePicker.setValue(LocalDate.now());

        taskListView.setCellFactory(listView -> new TaskCell());
        taskListView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            showTaskDetail(newVal);
        });

        updateViewStyle();
        initializeReminderControls();
        refreshTaskList();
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
        taskListView.getItems().setAll(filtered);

        if (previouslySelected != null && filtered.contains(previouslySelected)) {
            taskListView.getSelectionModel().select(previouslySelected);
        } else if (!filtered.isEmpty()) {
            taskListView.getSelectionModel().select(0);
        } else {
            clearDetailPanel();
        }
    }

    private List<Task> filterTasks() {
        LocalDate date = datePicker.getValue();
        if (currentView == ViewMode.DAILY) {
            return allTasks.stream()
                    .filter(t -> t.getScheduledTime().equals(date))
                    .collect(Collectors.toList());
        } else {
            LocalDate weekStart = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            LocalDate weekEnd = weekStart.plusDays(6);
            return allTasks.stream()
                    .filter(t -> !t.getScheduledTime().isBefore(weekStart)
                            && !t.getScheduledTime().isAfter(weekEnd))
                    .collect(Collectors.toList());
        }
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
        selectedTask.setTitle(detailTitle.getText().trim());
        selectedTask.setScheduledTime(detailScheduledTime.getValue());
        selectedTask.setDeadline(detailDeadline.getValue());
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

        storage.save(allTasks);
        refreshTaskList();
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
        detailDeadline.setValue(task.getDeadline());
        detailNotes.setText(task.getNotes());

        LocalDateTime reminder = task.getReminderDateTime();
        if (reminder != null) {
            reminderDatePicker.setValue(reminder.toLocalDate());
            reminderHourCombo.setValue(reminder.getHour());
            reminderMinuteCombo.setValue(reminder.getMinute());
        } else {
            reminderDatePicker.setValue(null);
            reminderHourCombo.setValue(null);
            reminderMinuteCombo.setValue(null);
        }
    }

    private void clearDetailPanel() {
        selectedTask = null;
        detailTitle.clear();
        detailScheduledTime.setValue(null);
        detailDeadline.setValue(null);
        detailNotes.clear();
        reminderDatePicker.setValue(null);
        reminderHourCombo.setValue(null);
        reminderMinuteCombo.setValue(null);
    }

    // ===== 提醒控件 =====

    private void initializeReminderControls() {
        for (int i = 0; i < 24; i++) {
            reminderHourCombo.getItems().add(i);
        }
        for (int i = 0; i < 60; i++) {
            reminderMinuteCombo.getItems().add(i);
        }
    }

    public void setNotificationHelper(NotificationHelper notifier) {
        this.notifier = notifier;
        this.reminderService = new ReminderService(storage, allTasks, notifier);
        this.reminderService.start();
    }

    public void shutdown() {
        if (reminderService != null) {
            reminderService.shutdown();
        }
        if (notifier != null) {
            notifier.removeTray();
        }
    }

    // ===== 自定义 ListCell =====

    private class TaskCell extends ListCell<Task> {
        private final CheckBox checkBox = new CheckBox();
        private final Label titleLabel = new Label();
        private final HBox hbox = new HBox(8, checkBox, titleLabel);

        public TaskCell() {
            checkBox.setOnAction(e -> {
                Task task = getItem();
                if (task != null) {
                    task.setCompleted(checkBox.isSelected());
                    storage.save(allTasks);
                    refreshTaskList();
                }
            });
        }

        @Override
        protected void updateItem(Task task, boolean empty) {
            super.updateItem(task, empty);
            if (empty || task == null) {
                setGraphic(null);
            } else {
                checkBox.setSelected(task.isCompleted());
                titleLabel.setText(task.getTitle());
                if (task.isCompleted()) {
                    titleLabel.setStyle("-fx-text-fill: #999; -fx-strikethrough: true;");
                } else {
                    titleLabel.setStyle("");
                }
                setGraphic(hbox);
            }
        }
    }
}
