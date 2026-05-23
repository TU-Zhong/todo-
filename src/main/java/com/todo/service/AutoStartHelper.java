package com.todo.service;

import java.io.File;
import java.io.IOException;

public class AutoStartHelper {

    private static final File STARTUP_DIR = new File(
            System.getenv("APPDATA"),
            "Microsoft\\Windows\\Start Menu\\Programs\\Startup");
    private static final String LINK_NAME = "todo-app.lnk";

    public static boolean isEnabled() {
        return new File(STARTUP_DIR, LINK_NAME).exists();
    }

    public static void enable() {
        String jarPath = AutoStartHelper.class.getProtectionDomain()
                .getCodeSource().getLocation().getPath();
        if (jarPath.startsWith("/")) {
            jarPath = jarPath.substring(1);
        }
        jarPath = jarPath.replace("/", "\\");

        String ps = "$ws = New-Object -ComObject WScript.Shell; "
                + "$s = $ws.CreateShortcut('"
                + new File(STARTUP_DIR, LINK_NAME).getAbsolutePath()
                + "'); $s.TargetPath = 'javaw'; "
                + "$s.Arguments = '-jar \\\"" + jarPath + "\\\"'; "
                + "$s.WorkingDirectory = '"
                + new File(jarPath).getParent() + "'; "
                + "$s.Save()";

        try {
            new ProcessBuilder("powershell", "-NoProfile", "-Command", ps)
                    .start().waitFor();
        } catch (IOException | InterruptedException ignored) {
        }
    }

    public static void disable() {
        File link = new File(STARTUP_DIR, LINK_NAME);
        if (link.exists()) {
            link.delete();
        }
    }
}
