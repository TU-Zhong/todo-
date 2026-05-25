package com.todo.sync;

public class SyncConfig {
    private String remoteUrl;
    private String username;
    private String token;
    private String branch;
    private boolean autoSyncEnabled;
    private int autoSyncInterval;
    private String autoSyncDirection;

    public SyncConfig() {
        this.remoteUrl = "";
        this.username = "";
        this.token = "";
        this.branch = "main";
        this.autoSyncEnabled = false;
        this.autoSyncInterval = 30;
        this.autoSyncDirection = "pull";
    }

    public String getRemoteUrl() { return remoteUrl; }
    public void setRemoteUrl(String remoteUrl) { this.remoteUrl = remoteUrl; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getBranch() { return branch; }
    public void setBranch(String branch) { this.branch = branch; }

    public boolean isAutoSyncEnabled() { return autoSyncEnabled; }
    public void setAutoSyncEnabled(boolean autoSyncEnabled) { this.autoSyncEnabled = autoSyncEnabled; }

    public int getAutoSyncInterval() { return autoSyncInterval; }
    public void setAutoSyncInterval(int autoSyncInterval) { this.autoSyncInterval = autoSyncInterval; }

    public String getAutoSyncDirection() { return autoSyncDirection; }
    public void setAutoSyncDirection(String autoSyncDirection) { this.autoSyncDirection = autoSyncDirection; }
}
