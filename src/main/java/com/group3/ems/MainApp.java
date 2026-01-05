package com.group3.ems;

/**
 * @author group3
 */

import com.group3.ems.config.AppConfig;
import com.group3.ems.config.DatabaseConnection;
import com.group3.ems.utils.LocalStorageUtil;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {

    private static Stage primaryStageRef;
    private static final AppConfig APP_CONFIG = new AppConfig();

    @Override
    public void init() {
        LocalStorageUtil.clearCurrentUser();
        DatabaseConnection.open();
            // DatabaseConnection.executeSQLFromFile("/sql/setup.sql");
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        primaryStageRef = primaryStage;
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/root.fxml"));
        loader.setControllerFactory(APP_CONFIG::createController);
        Parent root = loader.load();
        primaryStage.setTitle("EventHub");
        primaryStage.setWidth(1400);
        primaryStage.setHeight(900);
        primaryStage.setResizable(false);
        primaryStage.setScene(new Scene(root));
        primaryStage.show();
    }

    @Override
    public void stop() {
        LocalStorageUtil.clearCurrentUser();
        DatabaseConnection.close();
    }

    public static void main(String[] args) {
        launch(args);
    }

    public static void switchScene(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(MainApp.class.getResource(fxmlPath));
            loader.setControllerFactory(APP_CONFIG::createController);
            Parent root = loader.load();
            if (primaryStageRef != null) {
                Scene scene = new Scene(root);
                scene.getStylesheets().add(MainApp.class.getResource("/css/style.css").toExternalForm());
                primaryStageRef.setScene(scene);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static AppConfig getAppConfig() {
        return APP_CONFIG;
    }
}

