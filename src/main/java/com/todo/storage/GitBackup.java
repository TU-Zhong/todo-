package com.todo.storage;

import java.io.File;
import java.io.IOException;

public class GitBackup {

    private static final File REPO_DIR = new File(System.getProperty("user.dir"));

    public static void commitAsync(File dataFile) {
        new Thread(() -> commit(dataFile), "git-backup").start();
    }

    private static void commit(File dataFile) {
        try {
            if (!new File(REPO_DIR, ".git").exists()) return;
            String relPath = REPO_DIR.toPath().relativize(dataFile.toPath()).toString().replace("\\", "/");
            run("git", "add", relPath);
            run("git", "commit", "-m", "auto: data snapshot");
        } catch (Exception ignored) {
        }
    }

    private static void run(String... cmd) throws IOException, InterruptedException {
        Process p = new ProcessBuilder(cmd)
                .directory(REPO_DIR)
                .redirectErrorStream(true)
                .start();
        p.waitFor();
    }
}
