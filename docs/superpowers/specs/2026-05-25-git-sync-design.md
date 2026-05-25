# Git Sync Feature Design

## Overview

对话框式的 Git 同步功能：配置远程仓库后，可手动或定时将数据文件推送到远程仓库。数据使用独立 git 仓库，与项目代码隔离。

---

## Architecture

```
com.todo
├── storage/
│   ├── TaskStorage.java        ← 改：保存后调用 SyncService.onDataChanged()
│   └── GitBackup.java          ← 保持（本地快照备份）
├── sync/                       ← 新增包
│   ├── SyncService.java        ← 核心：管理独立 git 仓库、push/pull、定时
│   ├── SyncConfig.java         ← 配置模型：url/user/token/branch/autoInterval/direction
│   └── SyncConfigStorage.java  ← JSON 持久化 sync-config.json
└── controller/
    └── SyncDialogController.java ← FXML 控制器（三Tab对话框）

resources/
└── sync-dialog.fxml             ← 新增：同步对话框布局
```

---

## Data Flow

```
todo-data.json (工作数据)
       │ save
       ▼
sync-data/todo-data.json (独立git仓库)
       │ git push/pull
       ▼
   远程仓库
```

### 保存流程

```
TaskStorage.save() → 写入 todo-data.json
                  → 复制到 sync-data/todo-data.json
                  → SyncService.onDataChanged()
                      → sync-data/ 内 git add + commit
```

### Push 流程

```
用户点击 [推送] → SyncService.push()
  → cd sync-data/ && git push origin <branch>
  → 使用配置的 username + token (https://user:token@url)
```

### Pull 流程

```
用户点击 [拉取] → SyncService.pull()
  → cd sync-data/ && git pull origin <branch>
  → 如有冲突：保留本地版本
  → 将 sync-data/todo-data.json 复制回根目录
  → 触发 UI 刷新
```

---

## SyncConfig Model

| Field | Type | Default | Description |
|-------|------|---------|-------------|
| `remoteUrl` | String | `""` | 远程仓库 URL |
| `username` | String | `""` | 认证用户名 |
| `token` | String | `""` | Personal Access Token |
| `branch` | String | `"main"` | 分支名 |
| `autoSyncEnabled` | boolean | `false` | 是否启用定时同步 |
| `autoSyncInterval` | int | `30` | 定时间隔（分钟） |
| `autoSyncDirection` | String | `"pull"` | pull / push / both |

配置保存在 `sync-config.json`（与 `todo-data.json` 同级）。

---

## SyncDialog UI

### 触发

左侧导航栏底部新增 「🔄 同步设置」按钮 → 打开 SyncDialog（Stage, Modality.APPLICATION_MODAL）

### Tab 1: 仓库配置

- 远程仓库 URL TextField
- 用户名 TextField
- Token PasswordField
- 分支 TextField
- 「测试连接」Button — 尝试 `git ls-remote`
- 「保存配置」Button

### Tab 2: 手动同步

- 「⬇ 拉取」Button
- 「⬆ 推送」Button
- 状态标签（上次同步时间、结果）
- 冲突提示

### Tab 3: 定时同步

- CheckBox 启用/禁用
- 间隔输入（分钟）
- 方向 RadioButton（仅拉取/仅推送/拉取+推送）
- 「保存」Button

---

## Error Handling

- git 未安装 → 弹 Alert 提示安装 git
- 网络错误 → 状态标签显示 "连接失败"
- 认证失败 → "用户名或Token错误"
- 冲突 → 保留本地，备份远程为 todo-data.json.remote
- sync-data/ 未初始化 → 自动 `git init` + `git remote add`

---

## File Change Summary

| File | Action |
|------|--------|
| `sync/SyncConfig.java` | **New** |
| `sync/SyncConfigStorage.java` | **New** |
| `sync/SyncService.java` | **New** |
| `sync-dialog.fxml` | **New** |
| `SyncDialogController.java` | **New** |
| `MainController.java` | Modify (+ sync dialog button handler) |
| `main.fxml` | Modify (+ sync button in left nav) |
| `TaskStorage.java` | Modify (+ call SyncService.onDataChanged) |
| `GitBackup.java` | Keep (unchanged) |
