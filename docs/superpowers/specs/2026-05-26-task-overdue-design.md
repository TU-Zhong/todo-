# Task Overdue Feature Design

**Date:** 2026-05-26  
**Status:** Approved

## Overview

Highlight overdue tasks in the task list with color-coded badges and a dedicated overdue section pinned to the top of the list.

## Overdue Rules

A task is marked as overdue when:

| Type | Condition | Color |
|------|-----------|-------|
| Task Overdue | `task.deadline < today AND !task.isCompleted` | Red `#d9534f` |
| Assignee Overdue | Any `assignee.deadline < now AND !assignee.isCompleted` | Orange `#f0ad4e` |

A task can have both badges simultaneously.

## Task Cell Design

Each task cell gains:
- **Left color bar** — 3px border matching the most severe overdue type (task overdue = red, assignee overdue = orange)
- **Badge labels** — right-aligned, clickable text badges showing "任务超时" and/or "责任人超时"

### Badge Click Behavior

| Badge | Action |
|-------|--------|
| 任务超时 | Select task → switch detail tab to "基本信息" |
| 责任人超时 | Select task → switch detail tab to "责任人" |

## Overdue Section

An overdue section appears at the top of the task list (above normal tasks):

- Header: "⏰ 已超时 (N)" with count badge
- Toggle button: "▲ 隐藏" to collapse the section
- When hidden, the list reverts to a standard flat list (no grouping)
- Toggle state is NOT persisted — always shown by default on startup

## Overdue and Date Filtering

Overdue tasks respect the current view filter (daily/weekly date range). Only tasks matching the current date view AND meeting overdue criteria appear in the overdue section.

## Files Modified

| File | Changes |
|------|---------|
| `MainController.java` | Update `TaskCell.updateItem()` for color bars + badges; add overdue filtering logic; add overdue section toggle; badge click tab switching; overdue refresh on data changes |
| `main.fxml` | Add overdue section container above task list items |

## Non-goals

- No persistence of overdue toggle state
- No separate overdue icon/indicator outside the task list
- No overdue notifications (existing reminder system handles that)
- No changes to the completed view
