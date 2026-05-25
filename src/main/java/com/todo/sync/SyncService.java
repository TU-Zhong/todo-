package com.todo.sync;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class SyncService {

    private static final Path DATA_FILE = Paths.get("todo-data.json");
    private static final Path SYNC_DIR = Paths.get("sync-data");
    private static final Path SYNC_DATA_FILE = SYNC_DIR.resolve("todo-data.json");

    private static SyncConfig config;
    private static ScheduledExecutorService autoSyncScheduler;
    private static Consumer<String> onStatusChange;

    public static void init(Consumer<String> statusCallback) {
        onStatusChange = statusCallback;
        config = SyncConfigStorage.load();
        ensureSyncRepo();
    }

    public static SyncConfig getConfig() { return config; }

    public static void saveConfig(SyncConfig cfg) {
        config = cfg;
        SyncConfigStorage.save(cfg);
        ensureSyncRepo();
        restartAutoSync();
    }

    public static void onDataChanged() {
        try {
            ensureSyncRepo();
            Files.createDirectories(SYNC_DIR);
            Files.copy(DATA_FILE, SYNC_DATA_FILE, StandardCopyOption.REPLACE_EXISTING);
            runGit("add", "todo-data.json");
            runGit("commit", "-m", "auto: data snapshot");
        } catch (Exception e) {
            System.err.println("[Sync] 本地提交失败: " + e.getMessage());
        }
    }

    public static String push() {
        System.err.println("[Sync] push() called, remoteUrl=" + config.getRemoteUrl());
        if (!checkConfigured()) return "请先配置远程仓库";
        try {
            ensureSyncRepo();
            String url = buildAuthUrl();
            System.err.println("[Sync] push authUrl=" + url.replaceAll(":.*@", ":****@"));
            try {
                runGit("pull", url, config.getBranch(), "--allow-unrelated-histories", "-X", "ours");
            } catch (Exception e) {
                System.err.println("[Sync] pre-push pull failed (ignored): " + e.getMessage());
            }
            onDataChanged();
            String result = runGit("push", "-u", url, config.getBranch());
            String msg = result.isEmpty() ? "推送成功" : result;
            reportStatus("推送成功: " + java.time.LocalDateTime.now().toString().substring(0, 16));
            return msg;
        } catch (Exception e) {
            System.err.println("[Sync] push exception: " + e.toString());
            String msg = "推送失败: " + e.getMessage();
            reportStatus(msg);
            return msg;
        }
    }

    public static String pull() {
        System.err.println("[Sync] pull() called, remoteUrl=" + config.getRemoteUrl());
        if (!checkConfigured()) return "请先配置远程仓库";
        try {
            ensureSyncRepo();
            String url = buildAuthUrl();
            System.err.println("[Sync] pull authUrl=" + url.replaceAll(":.*@", ":****@"));
            String result = runGit("pull", url, config.getBranch(), "--allow-unrelated-histories");
            if (Files.exists(SYNC_DATA_FILE)) {
                Files.copy(SYNC_DATA_FILE, DATA_FILE, StandardCopyOption.REPLACE_EXISTING);
            }
            String msg = result.isEmpty() ? "拉取成功" : result;
            reportStatus("拉取成功: " + java.time.LocalDateTime.now().toString().substring(0, 16));
            return msg;
        } catch (Exception e) {
            System.err.println("[Sync] pull exception: " + e.toString());
            String msg = "拉取失败: " + e.getMessage();
            reportStatus(msg);
            return msg;
        }
    }

    public static String testConnection() {
        if (!checkConfigured()) return "请先配置远程仓库";
        try {
            runGit("ls-remote", "--heads");
            return "连接成功";
        } catch (Exception e) {
            return "连接失败: " + e.getMessage();
        }
    }

    private static boolean checkConfigured() {
        return config.getRemoteUrl() != null && !config.getRemoteUrl().isEmpty();
    }

    private static void ensureSyncRepo() {
        try {
            Files.createDirectories(SYNC_DIR);
            if (!Files.exists(SYNC_DIR.resolve(".git"))) {
                runGit("init");
                runGit("config", "user.name", config.getUsername().isEmpty() ? "TodoApp" : config.getUsername());
                runGit("config", "user.email", "todo@local");
                runGit("checkout", "-b", config.getBranch());
                runGit("commit", "--allow-empty", "-m", "init");
                if (!config.getRemoteUrl().isEmpty()) {
                    runGit("remote", "add", "origin", config.getRemoteUrl());
                }
            } else if (!config.getRemoteUrl().isEmpty()) {
                try {
                    runGit("remote", "set-url", "origin", config.getRemoteUrl());
                } catch (Exception e) {
                    runGit("remote", "add", "origin", config.getRemoteUrl());
                }
            }
        } catch (Exception e) {
            System.err.println("[Sync] 初始化仓库失败: " + e.getMessage());
        }
    }

    private static String buildAuthUrl() {
        String url = config.getRemoteUrl();
        if (config.getUsername().isEmpty() || config.getToken().isEmpty()) {
            return url;
        }
        if (url.startsWith("https://")) {
            return "https://" + config.getUsername() + ":" + config.getToken()
                    + "@" + url.substring("https://".length());
        }
        return url;
    }

    private static String runGit(String... args) throws IOException, InterruptedException {
        // Prepend -c http.proxy= -c https.proxy= to disable global proxy
        String[] cmd = new String[args.length + 5];
        cmd[0] = "git";
        cmd[1] = "-c";
        cmd[2] = "http.proxy=";
        cmd[3] = "-c";
        cmd[4] = "https.proxy=";
        System.arraycopy(args, 0, cmd, 5, args.length);

        Process p = new ProcessBuilder(cmd)
                .directory(SYNC_DIR.toFile())
                .redirectErrorStream(true)
                .start();
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
        }
        int exit = p.waitFor();
        if (exit != 0 && !sb.toString().contains("Everything up-to-date")
                && !sb.toString().contains("Already up to date")
                && !sb.toString().contains("nothing to commit")) {
            throw new IOException(sb.toString().trim());
        }
        return sb.toString().trim();
    }

    private static void reportStatus(String msg) {
        if (onStatusChange != null) {
            javafx.application.Platform.runLater(() -> onStatusChange.accept(msg));
        }
    }

    private static void restartAutoSync() {
        if (autoSyncScheduler != null) {
            autoSyncScheduler.shutdownNow();
            autoSyncScheduler = null;
        }
        if (config.isAutoSyncEnabled() && config.getAutoSyncInterval() > 0) {
            autoSyncScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "auto-sync");
                t.setDaemon(true);
                return t;
            });
            autoSyncScheduler.scheduleAtFixedRate(() -> {
                try {
                    if ("pull".equals(config.getAutoSyncDirection())) {
                        pull();
                    } else if ("push".equals(config.getAutoSyncDirection())) {
                        push();
                    } else if ("both".equals(config.getAutoSyncDirection())) {
                        pull();
                        push();
                    }
                } catch (Exception ignored) {}
            }, config.getAutoSyncInterval(), config.getAutoSyncInterval(), TimeUnit.MINUTES);
        }
    }

    public static String getLastStatus() {
        return "就绪";
    }
}
