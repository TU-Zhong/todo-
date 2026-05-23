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

        if (trayIcon != null) {
            trayIcon.displayMessage("任务提醒", content, TrayIcon.MessageType.INFO);
        }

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
