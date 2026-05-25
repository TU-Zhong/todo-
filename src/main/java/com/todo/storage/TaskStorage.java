package com.todo.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.todo.model.Task;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.*;

public class TaskStorage {
    private static final Path DATA_FILE = Paths.get("todo-data.json");
    private static final int MAX_BACKUPS = 5;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final Gson gson;

    public TaskStorage() {
        gson = new GsonBuilder()
                .registerTypeAdapter(LocalDate.class, new LocalDateAdapter())
                .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
                .setPrettyPrinting()
                .create();
    }

    public List<Task> load() {
        // Try main file first
        if (Files.exists(DATA_FILE)) {
            List<Task> tasks = tryLoad(DATA_FILE);
            if (tasks != null) return tasks;
            System.err.println("[Todo] 主数据文件损坏，尝试恢复...");
        }

        // Fall back through backups
        for (int i = 0; i < MAX_BACKUPS; i++) {
            Path bak = backupPath(i);
            if (Files.exists(bak)) {
                List<Task> tasks = tryLoad(bak);
                if (tasks != null) {
                    System.err.println("[Todo] 已从备份 " + bak.getFileName() + " 恢复数据");
                    return tasks;
                }
            }
        }

        System.err.println("[Todo] 所有备份均不可用，从零开始");
        return new ArrayList<>();
    }

    private List<Task> tryLoad(Path file) {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Type listType = new TypeToken<List<Task>>(){}.getType();
            List<Task> tasks = gson.fromJson(reader, listType);
            return tasks != null ? tasks : new ArrayList<>();
        } catch (Exception e) {
            return null;
        }
    }

    public void save(List<Task> tasks) {
        // 1. Write to temp file first (atomic write)
        Path tmpFile = Paths.get(DATA_FILE + ".tmp");
        try (Writer writer = Files.newBufferedWriter(tmpFile, StandardCharsets.UTF_8)) {
            gson.toJson(tasks, writer);
        } catch (IOException e) {
            e.printStackTrace();
            return;
        }

        // 2. Rotate backups
        try {
            Path oldest = backupPath(MAX_BACKUPS - 1);
            Files.deleteIfExists(oldest);
            for (int i = MAX_BACKUPS - 1; i > 0; i--) {
                Path src = backupPath(i - 1);
                Path dst = backupPath(i);
                Files.deleteIfExists(dst);
                if (Files.exists(src)) {
                    Files.move(src, dst);
                }
            }
            if (Files.exists(DATA_FILE)) {
                Files.move(DATA_FILE, backupPath(0), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            System.err.println("[Todo] 备份轮转失败: " + e.getMessage());
        }

        // 3. Move temp to real file
        try {
            Files.move(tmpFile, DATA_FILE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            e.printStackTrace();
            return;
        }

        // 4. Git commit (async, silent)
        GitBackup.commitAsync(DATA_FILE.toFile());

        // 5. Sync service (data-only git repo)
        try {
            com.todo.sync.SyncService.onDataChanged();
        } catch (Exception e) {
            System.err.println("[Todo] 同步提交失败: " + e.getMessage());
        }
    }

    private static Path backupPath(int index) {
        return Paths.get(DATA_FILE + ".bak." + index);
    }

    private static class LocalDateAdapter implements JsonSerializer<LocalDate>, JsonDeserializer<LocalDate> {
        @Override
        public JsonElement serialize(LocalDate src, Type typeOfSrc, JsonSerializationContext context) {
            return new JsonPrimitive(src.format(DATE_FMT));
        }

        @Override
        public LocalDate deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context)
                throws JsonParseException {
            return LocalDate.parse(json.getAsString(), DATE_FMT);
        }
    }

    private static class LocalDateTimeAdapter implements JsonSerializer<LocalDateTime>, JsonDeserializer<LocalDateTime> {
        @Override
        public JsonElement serialize(LocalDateTime src, Type typeOfSrc, JsonSerializationContext context) {
            return new JsonPrimitive(src.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        }

        @Override
        public LocalDateTime deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context)
                throws JsonParseException {
            String text = json.getAsString();
            try {
                return LocalDateTime.parse(text, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            } catch (DateTimeParseException e) {
                return LocalDate.parse(text, DateTimeFormatter.ISO_LOCAL_DATE).atStartOfDay();
            }
        }
    }
}
