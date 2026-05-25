# Task Enhancements Design

## Overview

为 Todo 应用添加四个功能：任务优先级、责任人跟踪、拖拽排序持久化、已完成项目独立视图。详情面板重构为 TabPane 双 Tab 结构。

---

## Architecture

```
com.todo
├── model/
│   ├── Task.java              ← 改：+priority, +order, +assignees
│   └── Assignee.java          ← 新增：责任人子实体
├── storage/TaskStorage.java   ← 不变：Gson 自动适配新字段
├── service/
│   ├── ReminderService.java   ← 改：+Assignee deadline 扫描
│   └── NotificationHelper.java ← 改：+show(Task, Assignee) 重载
├── controller/MainController.java ← 改：校验/Tab绑定/责任人CRUD/拖拽/已完成视图
└── resources/main.fxml         ← 改：详情面板 TabPane + 左栏按钮 + 已完成 TableView
```

---

## Model Changes

### Task 新增字段

| Field | Type | Default | Description |
|-------|------|---------|-------------|
| `priority` | `String` | `null` | "高" / "中" / "低"，null 表示未设置 |
| `order` | `int` | `0` | 排序序号，拖拽时更新 |
| `assignees` | `List<Assignee>` | `[]` | 责任人列表 |

### Assignee (新增)

| Field | Type | Default | Description |
|-------|------|---------|-------------|
| `name` | `String` | `""` | 姓名 |
| `responsibility` | `String` | `""` | 负责事项 |
| `deadline` | `LocalDate` | `null` | 截止日期，可选 |
| `createdAt` | `LocalDateTime` | `now()` | 分配时间，构造时自动设置 |
| `isCompleted` | `boolean` | `false` | 完成状态 |
| `reminderNotified` | `boolean` | `false` | 防重复通知标志 |

### JSON 兼容性

- `priority`/`order`/`assignees` 在旧 JSON 中缺失 → Gson 默认 `null`/`0`/`[]`
- 旧数据无痛升级，无需迁移脚本

---

## Validation

保存时校验（`saveTaskDetail` 开头），失败弹 `Alert(AlertType.WARNING)`：

| # | 校验 | 规则 |
|---|------|------|
| 1 | 标题 | `title.trim()` 不能为空 |
| 2 | 截止日期 | 若 `deadline != null`，必须 `>= scheduledTime` |

优先级由 ComboBox 限定值，无需代码校验。

---

## UI Changes

### 详情面板：TabPane 双 Tab

```
VBox (详情面板, 280px)
├── Label "任务详情"
├── TabPane
│   ├── Tab "基本信息"
│   │   ├── 标题 TextField
│   │   ├── 安排日期 DatePicker
│   │   ├── 截止日期 DatePicker
│   │   ├── 任务等级 ComboBox（无/高/中/低，彩色徽章渲染）
│   │   ├── 提醒时间 HBox（DatePicker + 时 + 分 ComboBox）
│   │   └── 备注 TextArea
│   └── Tab "责任人"
│       ├── TableView（姓名 | 负责事项 | 截止 | ✓ | ✕删除）
│       └── HBox 内联添加行（TextField×2 + DatePicker + [+]按钮）
├── Button "保存修改"  ← TabPane 外面，始终可见
└── Button "删除任务"
```

### 优先级视觉

- ComboBox：彩色徽章样式（高=红 / 中=橙 / 低=蓝）
- ListView 任务列表：标题前显示彩色小徽章

### 左侧导航

新增「已完成项目」按钮（样式 `#5bc0de`）。点击后中心区域在「任务列表」和「已完成列表」之间切换。

### 已完成视图

- 隐藏 `taskListView`，显示 `completedTableView`
- 列：标题 | 完成日期 | 等级 | 安排日期
- 数据源：`allTasks.filter(isCompleted && 符合当前日期/周)`
- 跟随当前每日/每周视图和日期选择

### 拖拽排序

- `ListView` CellFactory 挂拖拽事件（DragDetected / DragOver / Dropped）
- Drop 后重排 `ObservableList`，更新 `Task.order`，保存 JSON
- 视觉反馈：目标位置高亮底边框

---

## ReminderService Changes

每 30 秒轮询新增 Assignee deadline 检查：

```
checkReminders():
  for each task:
    // 任务级提醒（已有）
    if task.reminderDateTime <= now && !task.reminderNotified:
      notifier.show(task)
      task.reminderNotified = true

    // 责任人截止日期提醒（新增）
    for each assignee in task.assignees:
      if assignee.deadline != null
         && LocalDateTime.of(deadline, 09:00) <= now
         && !assignee.reminderNotified:
        notifier.show(task, assignee)
        assignee.reminderNotified = true
```

### NotificationHelper 新增重载

```java
public void show(Task task, Assignee assignee)
// 通知内容："任务「{task.title}」- 责任人「{assignee.name}」的截止日期已到"
```

---

## Data Flow

```
用户设置优先级/责任人 → 保存 → validate → 回写 Task → storage.save(JSON)
                                                              ↓
拖拽排序 → DragEvent → 重排 List → 更新 order → storage.save(JSON)
                                                              ↓
ReminderService 每30秒 ─── 扫描 reminderDateTime + assignee.deadline
                       └── NotificationHelper → SystemTray + Alert
```

---

## File Change Summary

| File | Action | Scope |
|------|--------|-------|
| `Task.java` | Modify | +3 fields |
| `Assignee.java` | **New** | ~50 lines |
| `main.fxml` | Modify | TabPane restructure, new button, hidden TableView |
| `MainController.java` | Modify | +~200 lines |
| `ReminderService.java` | Modify | +~20 lines |
| `NotificationHelper.java` | Modify | +1 overloaded method |

**Unchanged**: `TaskStorage.java`, `AutoStartHelper.java`, `Launcher.java`, `Main.java`, `pom.xml`

**No new dependencies** — all JavaFX standard controls.
