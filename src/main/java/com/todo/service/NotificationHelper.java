package com.todo.service;

import com.todo.model.Assignee;
import com.todo.model.Task;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;

import java.awt.Color;
import java.awt.EventQueue;
import java.awt.Graphics;
import java.awt.MenuItem;
import java.awt.CheckboxMenuItem;
import java.awt.PopupMenu;
import java.awt.SystemTray;
import java.awt.Toolkit;
import java.awt.TrayIcon;
import java.awt.event.ItemEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.InvocationTargetException;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class NotificationHelper {

    private TrayIcon trayIcon;
    private final CheckboxMenuItem autoStartItem;
    private final Runnable onShowWindow;
    private final Runnable onExit;
    private final BooleanSupplier isAutoStartEnabled;
    private final Consumer<Boolean> onToggleAutoStart;

    public NotificationHelper(Runnable onShowWindow, Runnable onExit,
                              BooleanSupplier isAutoStartEnabled,
                              Consumer<Boolean> onToggleAutoStart) {
        this.onShowWindow = onShowWindow;
        this.onExit = onExit;
        this.isAutoStartEnabled = isAutoStartEnabled;
        this.onToggleAutoStart = onToggleAutoStart;
        this.autoStartItem = new CheckboxMenuItem("Launch on Startup");
        initTray();
    }

    private void initTray() {
        if (!SystemTray.isSupported()) {
            return;
        }
        try {
            EventQueue.invokeAndWait(() -> {
                try {
                    java.awt.Image image = loadTrayImage();
                    trayIcon = new TrayIcon(image, "Todo");
                    trayIcon.setImageAutoSize(true);

                    PopupMenu menu = new PopupMenu();

                    MenuItem showItem = new MenuItem("Show Window");
                    showItem.addActionListener(e -> Platform.runLater(onShowWindow));
                    menu.add(showItem);

                    menu.addSeparator();

                    autoStartItem.setState(isAutoStartEnabled.getAsBoolean());
                    autoStartItem.addItemListener(e -> {
                        boolean enabled = e.getStateChange() == ItemEvent.SELECTED;
                        onToggleAutoStart.accept(enabled);
                    });
                    menu.add(autoStartItem);

                    menu.addSeparator();

                    MenuItem exitItem = new MenuItem("Exit");
                    exitItem.addActionListener(e -> onExit.run());
                    menu.add(exitItem);

                    trayIcon.setPopupMenu(menu);
                    trayIcon.addActionListener(e -> Platform.runLater(onShowWindow));

                    SystemTray.getSystemTray().add(trayIcon);
                } catch (Exception e) {
                    System.err.println("[Todo] Tray init failed: " + e.getMessage());
                }
            });
        } catch (InvocationTargetException | InterruptedException e) {
            System.err.println("[Todo] AWT thread init failed: " + e.getMessage());
        }
    }

    public void show(Task task) {
        String content = formatContent(task);

        if (trayIcon != null) {
            trayIcon.displayMessage("Task Reminder", content, TrayIcon.MessageType.INFO);
        }

        Platform.runLater(() -> {
            Alert alert = new Alert(AlertType.INFORMATION);
            alert.setTitle("任务提醒");
            alert.setHeaderText(task.getTitle());
            alert.setContentText(content);
            alert.show();
        });
    }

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

    private java.awt.Image loadTrayImage() {
        java.net.URL iconUrl = getClass().getResource("/icon.png");
        if (iconUrl != null) {
            java.awt.Image image = Toolkit.getDefaultToolkit().getImage(iconUrl);
            if (image.getWidth(null) > 0) {
                return image;
            }
        }
        BufferedImage bi = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics g = bi.createGraphics();
        g.setColor(new Color(74, 144, 217));
        g.fillRect(0, 0, 16, 16);
        g.setColor(Color.WHITE);
        g.drawString("T", 4, 13);
        g.dispose();
        return bi;
    }

    public void removeTray() {
        if (trayIcon != null) {
            SystemTray.getSystemTray().remove(trayIcon);
        }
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
