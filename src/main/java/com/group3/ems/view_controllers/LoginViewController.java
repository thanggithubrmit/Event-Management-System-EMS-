package com.group3.ems.view_controllers;

/**
 * @author group3
 */

import com.group3.ems.MainApp;
import com.group3.ems.controllers.AuthControllerAPI;
import com.group3.ems.models.enums.Role;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LoginViewController {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoginViewController.class);
    private final AuthControllerAPI authControllerAPI;

    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Button loginButton;

    public LoginViewController(AuthControllerAPI authControllerAPI) {
        this.authControllerAPI = authControllerAPI;
    }

    @FXML
    private void handleLogin() {
        String username = usernameField != null ? usernameField.getText() : "";
        String password = passwordField != null ? passwordField.getText() : "";

        if (username.isBlank() || password.isBlank()) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Validation Error");
            alert.setHeaderText(null);
            alert.setContentText("Please enter both username and password.");
            alert.showAndWait();
            return;
        }

        // Disable login button during login process
        if (loginButton != null) {
            loginButton.setDisable(true);
            loginButton.setText("Logging in...");
        }

        // Run login in background thread
        Task<AuthControllerAPI.LoginResult> loginTask = new Task<AuthControllerAPI.LoginResult>() {
            @Override
            protected AuthControllerAPI.LoginResult call() throws Exception {
                return authControllerAPI.login(username, password);
            }
        };

        loginTask.setOnSucceeded(e -> {
            Platform.runLater(() -> {
                AuthControllerAPI.LoginResult result = loginTask.getValue();
                if (result.success() && result.person() != null) {
                    switchToDashboard(result.role());
                } else {
                    showErrorAlert("Login failed", result.message());
                }
                // Re-enable login button
                if (loginButton != null) {
                    loginButton.setDisable(false);
                    loginButton.setText("Login");
                }
            });
        });

        loginTask.setOnFailed(e -> {
            LOGGER.error("Login task failed", loginTask.getException());
            Platform.runLater(() -> {
                showErrorAlert("Login Error", 
                    "An error occurred during login: " + 
                    (loginTask.getException() != null ? loginTask.getException().getMessage() : "Unknown error"));
                // Re-enable login button
                if (loginButton != null) {
                    loginButton.setDisable(false);
                    loginButton.setText("Login");
                }
            });
        });

        new Thread(loginTask).start();
    }

    private void showErrorAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    private void switchToRegister() {
        MainApp.switchScene("/views/register.fxml");
    }

    @FXML
    private void backToMainDashboard() {
        MainApp.switchScene("/views/root.fxml");
    }

    private void switchToDashboard(Role role) {
        String fxml = switch (role) {
            case ATTENDEE -> "/views/attendee-dashboard.fxml";
            case PRESENTER -> "/views/presenter-dashboard.fxml";
            case EVENT_ADMIN -> "/views/event-admin-dashboard.fxml";
            case SYSTEM_ADMIN -> "/views/system-admin-dashboard.fxml";
            default -> "/views/root.fxml";
        };
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
            loader.setControllerFactory(MainApp.getAppConfig()::createController);
            Scene scene = new Scene(loader.load());
            scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());
            Stage stage = (Stage) loginButton.getScene().getWindow();
            stage.setScene(scene);
        } catch (Exception e) {
            // Fallback to main dashboard
            MainApp.switchScene("/views/root.fxml");
        }
    }
}