package com.todo.sync;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class SyncConfigStorage {
    private static final Path CONFIG_FILE = Paths.get("sync-config.json");
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public static SyncConfig load() {
        if (!Files.exists(CONFIG_FILE)) {
            return new SyncConfig();
        }
        try (Reader reader = Files.newBufferedReader(CONFIG_FILE, StandardCharsets.UTF_8)) {
            SyncConfig cfg = gson.fromJson(reader, SyncConfig.class);
            return cfg != null ? cfg : new SyncConfig();
        } catch (Exception e) {
            return new SyncConfig();
        }
    }

    public static void save(SyncConfig config) {
        try (Writer writer = Files.newBufferedWriter(CONFIG_FILE, StandardCharsets.UTF_8)) {
            gson.toJson(config, writer);
        } catch (IOException e) {
            System.err.println("[Sync] 保存配置失败: " + e.getMessage());
        }
    }
}
