package com.todo.controller;

import com.todo.sync.SyncConfig;
import com.todo.sync.SyncService;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;

import java.net.URL;
import java.util.ResourceBundle;

public class SyncDialogController implements Initializable {

    @FXML private TabPane syncTabPane;
    @FXML private TextField remoteUrlField;
    @FXML private TextField usernameField;
    @FXML private PasswordField tokenField;
    @FXML private TextField branchField;
    @FXML private Label syncStatusLabel;
    @FXML private CheckBox autoSyncCheckBox;
    @FXML private TextField autoSyncIntervalField;
    @FXML private RadioButton pullOnlyRadio;
    @FXML private RadioButton pushOnlyRadio;
    @FXML private RadioButton bothRadio;
    @FXML private ToggleGroup syncDirectionGroup;

    private Runnable onDataReload;

    public void setOnDataReload(Runnable onDataReload) {
        this.onDataReload = onDataReload;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        SyncConfig cfg = SyncService.getConfig();
        remoteUrlField.setText(cfg.getRemoteUrl());
        usernameField.setText(cfg.getUsername());
        tokenField.setText(cfg.getToken());
        branchField.setText(cfg.getBranch());
        autoSyncCheckBox.setSelected(cfg.isAutoSyncEnabled());
        autoSyncIntervalField.setText(String.valueOf(cfg.getAutoSyncInterval()));
        switch (cfg.getAutoSyncDirection()) {
            case "push": pushOnlyRadio.setSelected(true); break;
            case "both": bothRadio.setSelected(true); break;
            default: pullOnlyRadio.setSelected(true); break;
        }

        syncStatusLabel.setText(SyncService.getLastStatus());
    }

    @FXML
    private void testConnection() {
        saveConfigToService();
        String result = SyncService.testConnection();
        showAlert(result.startsWith("连接成功") ? Alert.AlertType.INFORMATION : Alert.AlertType.WARNING, result);
    }

    @FXML
    private void saveConfig() {
        saveConfigToService();
        showAlert(Alert.AlertType.INFORMATION, "配置已保存");
    }

    @FXML
    private void doPush() {
        saveConfigToService();
        String result = SyncService.push();
        syncStatusLabel.setText(result);
    }

    @FXML
    private void doPull() {
        saveConfigToService();
        String result = SyncService.pull();
        syncStatusLabel.setText(result);
        if (result.startsWith("拉取成功") && onDataReload != null) {
            onDataReload.run();
        }
    }

    @FXML
    private void saveAutoSync() {
        saveConfigToService();
        SyncConfig cfg = SyncService.getConfig();
        cfg.setAutoSyncEnabled(autoSyncCheckBox.isSelected());
        try {
            cfg.setAutoSyncInterval(Integer.parseInt(autoSyncIntervalField.getText()));
        } catch (NumberFormatException ignored) {}
        if (pushOnlyRadio.isSelected()) cfg.setAutoSyncDirection("push");
        else if (bothRadio.isSelected()) cfg.setAutoSyncDirection("both");
        else cfg.setAutoSyncDirection("pull");
        SyncService.saveConfig(cfg);
        showAlert(Alert.AlertType.INFORMATION, "定时同步设置已保存");
    }

    private void saveConfigToService() {
        SyncConfig cfg = SyncService.getConfig();
        cfg.setRemoteUrl(remoteUrlField.getText().trim());
        cfg.setUsername(usernameField.getText().trim());
        cfg.setToken(tokenField.getText().trim());
        cfg.setBranch(branchField.getText().trim().isEmpty() ? "main" : branchField.getText().trim());
        SyncService.saveConfig(cfg);
    }

    private void showAlert(Alert.AlertType type, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle("同步");
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.show();
    }
}
