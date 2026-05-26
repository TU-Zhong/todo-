package com.todo;

import com.todo.controller.MainController;
import com.todo.service.AutoStartHelper;
import com.todo.service.NotificationHelper;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        SingleInstance.lock(primaryStage);

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/main.fxml"));
        Parent root = loader.load();
        MainController controller = loader.getController();

        NotificationHelper notifier = new NotificationHelper(
                () -> {
                    primaryStage.show();
                    primaryStage.toFront();
                },
                () -> {
                    controller.shutdown();
                    Platform.exit();
                    System.exit(0);
                },
                AutoStartHelper::isEnabled,
                enabled -> {
                    if (enabled) {
                        AutoStartHelper.enable();
                    } else {
                        AutoStartHelper.disable();
                    }
                });

        controller.setNotificationHelper(notifier);

        Platform.setImplicitExit(false);
        primaryStage.setOnCloseRequest(e -> {
            e.consume();
            primaryStage.hide();
        });

        primaryStage.setTitle("Todo - 任务管理");
        Scene scene = new Scene(root);
        scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
