package com.group3.ems.view_controllers;

/**
 * @author group3
 */

import com.group3.ems.MainApp;
import com.group3.ems.controllers.AuthControllerAPI;
import com.group3.ems.controllers.NotificationControllerAPI;
import com.group3.ems.models.enums.Role;
import com.group3.ems.utils.LocalStorageUtil;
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

import java.time.LocalDateTime;
import java.util.Optional;

public class LoginViewController {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoginViewController.class);
    private final AuthControllerAPI authControllerAPI;
    private final NotificationControllerAPI notificationControllerAPI;

    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Button loginButton;

    public LoginViewController(AuthControllerAPI authControllerAPI) {
        this.authControllerAPI = authControllerAPI;
        this.notificationControllerAPI = MainApp.getAppConfig().getNotificationControllerAPI();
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
                    // Option B: compute "new since last login" using local storage timestamp.
                    Optional<LocalDateTime> prevLastLogin = LocalStorageUtil.readLastLoginAt();
                    LocalStorageUtil.writeLastLoginAt(LocalDateTime.now());

                    switchToDashboard(result.role());

                    // Do NOT block scene switch; query in background after navigation.
                    if (prevLastLogin.isPresent()) {
                        Task<Long> countTask = new Task<>() {
                            @Override
                            protected Long call() {
                                try {
                                    return notificationControllerAPI.getNewCountSince(prevLastLogin.get());
                                } catch (Exception ex) {
                                    return 0L;
                                }
                            }
                        };
                        countTask.setOnSucceeded(ev -> {
                            Long count = countTask.getValue();
                            if (count != null && count > 0) {
                                Platform.runLater(() -> {
                                    Alert a = new Alert(Alert.AlertType.INFORMATION);
                                    a.setTitle("Notifications");
                                    a.setHeaderText(null);
                                    a.setContentText("You have " + count + " new notification(s) since your last login.");
                                    a.show();
                                });
                            }
                        });
                        new Thread(countTask).start();
                    }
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
            case EVENT_ADMIN, SYSTEM_ADMIN -> "/views/root.fxml";
            default -> "/views/root.fxml";
        };
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
            loader.setControllerFactory(MainApp.getAppConfig()::createController);
            Scene scene = new Scene(loader.load());
            Stage stage = (Stage) loginButton.getScene().getWindow();
            stage.setScene(scene);
        } catch (Exception e) {
            // Fallback to main dashboard
            MainApp.switchScene("/views/root.fxml");
        }
    }
}