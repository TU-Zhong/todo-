package com.todo;

import javafx.application.Platform;

import java.io.*;
import java.net.*;

public class SingleInstance {

    private static final int PORT = 19876;
    private static final String HOST = "127.0.0.1";

    private ServerSocket serverSocket;

    public static void lock(javafx.stage.Stage primaryStage) {
        new SingleInstance().acquire(primaryStage);
    }

    private void acquire(javafx.stage.Stage primaryStage) {
        try {
            serverSocket = new ServerSocket();
            serverSocket.setReuseAddress(true);
            serverSocket.bind(new InetSocketAddress(HOST, PORT));
        } catch (BindException e) {
            sendFocusToExisting();
            System.exit(0);
        } catch (IOException e) {
            System.err.println("[SingleInstance] lock failed: " + e.getMessage());
            return;
        }

        Thread listener = new Thread(() -> {
            while (!serverSocket.isClosed()) {
                try (Socket client = serverSocket.accept()) {
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(client.getInputStream()));
                    String cmd = reader.readLine();
                    if ("focus".equals(cmd)) {
                        Platform.runLater(() -> {
                            primaryStage.show();
                            primaryStage.toFront();
                        });
                    }
                } catch (IOException ignored) {
                }
            }
        }, "single-instance-listener");
        listener.setDaemon(true);
        listener.start();
    }

    private void sendFocusToExisting() {
        try (Socket socket = new Socket(HOST, PORT);
             PrintWriter writer = new PrintWriter(socket.getOutputStream(), true)) {
            writer.println("focus");
        } catch (IOException e) {
            System.err.println("[SingleInstance] failed to contact existing instance: " + e.getMessage());
        }
    }
}
