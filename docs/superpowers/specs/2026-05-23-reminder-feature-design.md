# Reminder Feature Design

## Overview

为 Todo 应用添加灵活提醒功能：每个任务可设定独立的提醒时间，到达时触发系统托盘通知 + 应用内弹窗。

---

## Architecture

```
com.todo
├── model/Task.java              ← 修改：新增 reminderDateTime, reminderNotified
├── storage/TaskStorage.java     ← 修改：新增 LocalDateTime JSON 适配器
├── service/
│   ├── ReminderService.java     ← 新增：ScheduledExecutorService 轮询线程
│   └── NotificationHelper.java  ← 新增：SystemTray + JavaFX Alert
├── controller/MainController.java ← 修改：集成 ReminderService 生命周期
└── resources/main.fxml          ← 修改：新增提醒时间 UI 行
```

---

## Model Changes

### Task 新增字段

| Field | Type | Default | Description |
|-------|------|---------|-------------|
| `reminderDateTime` | `LocalDateTime` | `null` | 提醒时间，`null` 表示不启用提醒 |
| `reminderNotified` | `boolean` | `false` | 是否已通知，防止重复弹窗 |

向后兼容：旧 JSON 文件缺少这两个字段时，Gson 自动使用 `null` / `false`，无需迁移。

### Storage Changes

- 新增 `LocalDateTimeAdapter`（`JsonSerializer` + `JsonDeserializer`），格式 `ISO_LOCAL_DATE_TIME`（`2026-05-23T14:30:00`）
- 注册到 `GsonBuilder`

---

## ReminderService (轮询线程)

- 使用 `ScheduledExecutorService(1, daemon thread)`
- `scheduleAtFixedRate(0, 30, SECONDS)`，每 30 秒扫描
- 持有 `TaskStorage` 和 `allTasks` 引用
- 每轮逻辑：
  1. 遍历 `allTasks`
  2. 找出 `!reminderNotified && reminderDateTime != null && reminderDateTime <= LocalDateTime.now()`
  3. 调用 `NotificationHelper.show(task)`（内部通过 `Platform.runLater` 处理 FX 线程）
  4. 设置 `reminderNotified = true`
  5. 调用 `storage.save(allTasks)` 持久化状态
- `shutdown()` 方法，在应用窗口关闭时调用

## NotificationHelper (通知机制)

### 系统托盘

- 首次通知时初始化 `SystemTray` + `TrayIcon`
- 使用 `java.awt.TrayIcon.MessageType.INFO`
- 若 `SystemTray.isSupported() == false`，静默退化，仅弹窗

### 应用内弹窗

- 通过 `Platform.runLater()` 切换 FX 线程
- `javafx.scene.control.Alert(AlertType.INFORMATION)`
- 内容：`提醒：{title}\n安排日期：{scheduledTime}\n截止日期：{deadline}\n备注：{notes}`

---

## UI Changes

### 详情面板右侧新增一行

位置：截止日期下方

控件：引入 `jfxtras` 的 `LocalDateTimePicker`（`org.jfxtras:jfxtras-controls`）

默认值为 `null`（不启用提醒）；用户点击选择后激活。

### pom.xml 新增依赖

```xml
<dependency>
    <groupId>org.jfxtras</groupId>
    <artifactId>jfxtras-controls</artifactId>
    <version>17.0.0</version>
</dependency>
```

---

## Data Flow

```
用户设置提醒时间 → 保存到 Task.reminderDateTime → save JSON
                              ↓
  ReminderService 每30秒轮询 → 检查条件匹配
                              ↓
  NotificationHelper.show()  → SystemTray + Platform.runLater(Alert)
                              ↓
  reminderNotified = true → save JSON（防重复）
```

---

## Lifecycle

- **启动**：`MainController.initialize()` 创建 `ReminderService` 并启动
- **关闭**：`primaryStage.setOnCloseRequest` → `reminderService.shutdown()`
- **已过期的提醒**：应用启动后第一轮扫描即捕获所有 `reminderDateTime <= now` 的任务

---

## Error Handling

- `SystemTray` 初始化失败 → 静默回退，仅弹窗
- JSON 序列化失败 → `TaskStorage.save()` 已有 try-catch，打印堆栈
- `jfxtras` 加载失败 → 回退方案：`DatePicker` + `hours/minutes ComboBox` 实现
