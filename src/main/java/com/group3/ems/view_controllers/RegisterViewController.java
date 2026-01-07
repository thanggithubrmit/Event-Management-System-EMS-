package com.group3.ems.view_controllers;

/**
 * @author group3
 */

import com.group3.ems.MainApp;
import com.group3.ems.controllers.AuthControllerAPI;
import com.group3.ems.utils.ValidationUtil;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;

public class RegisterViewController {

    private static final Logger LOGGER = LoggerFactory.getLogger(RegisterViewController.class);
    private static final LocalDate MIN_DOB = LocalDate.of(1900, 1, 1);
    private final AuthControllerAPI authControllerAPI;

    @FXML
    private TextField fullNameField;
    @FXML
    private DatePicker dobPicker;
    @FXML
    private TextField emailField;
    @FXML
    private TextField phoneField;
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private PasswordField confirmPasswordField;
    @FXML
    private ComboBox<String> roleComboBox;
    @FXML
    private Button registerButton;
    @FXML
    private Button backButton;

    public RegisterViewController(AuthControllerAPI authControllerAPI) {
        this.authControllerAPI = authControllerAPI;
    }

    @FXML
    private void handleRegister() {
        String fullName = text(fullNameField);
        LocalDate dob = dobPicker != null ? dobPicker.getValue() : null;
        String email = text(emailField);
        String phone = text(phoneField);
        String username = text(usernameField);
        String password = text(passwordField);
        String confirm = text(confirmPasswordField);
        String role = roleComboBox != null && roleComboBox.getValue() != null
                ? roleComboBox.getValue()
                : "";

        if (fullName.isBlank() || dob == null || email.isBlank() || username.isBlank() || phone.isBlank()
                || password.isBlank() || confirm.isBlank() || role.isBlank()) {
            showAlert(Alert.AlertType.ERROR, "Please fill in all required fields.");
            return;
        }

        if (dob.isAfter(LocalDate.now())) {
            showAlert(Alert.AlertType.ERROR, "Date of birth cannot be in the future.");
            return;
        }
        if (dob.isBefore(MIN_DOB)) {
            showAlert(Alert.AlertType.ERROR, "Date of birth must be on or after " + MIN_DOB + ".");
            return;
        }

        if (!ValidationUtil.isValidEmail(email)) {
            showAlert(Alert.AlertType.ERROR, "Please enter a valid email address.");
            return;
        }

        if (!ValidationUtil.isValidUsername(username)) {
            showAlert(Alert.AlertType.ERROR, "Username must be 3-50 characters and contain only letters, numbers, or underscore.");
            return;
        }

        if (!ValidationUtil.isValidPhone(phone)) {
            showAlert(Alert.AlertType.ERROR, "Please enter a valid phone number.");
            return;
        }

        if (!ValidationUtil.isValidPassword(password)) {
            showAlert(Alert.AlertType.ERROR,
                    "Password must be 8-15 chars with upper, lower, digit, and one of @ # $ ! % * ? & .");
            return;
        }

        if (!password.equals(confirm)) {
            showAlert(Alert.AlertType.ERROR, "Passwords do not match");
            return;
        }

        // Disable register button during registration
        if (registerButton != null) {
            registerButton.setDisable(true);
            registerButton.setText("Registering...");
        }

        // Run registration in background thread
        Task<AuthControllerAPI.LoginResult> registerTask = new Task<AuthControllerAPI.LoginResult>() {
            @Override
            protected AuthControllerAPI.LoginResult call() throws Exception {
                return authControllerAPI.register(fullName, dob, email, phone, username, password, role);
            }
        };

        registerTask.setOnSucceeded(e -> {
            Platform.runLater(() -> {
                AuthControllerAPI.LoginResult result = registerTask.getValue();
                if (result.success() && result.person() != null) {
                    MainApp.switchScene("/views/login.fxml");
                } else {
                    showAlert(Alert.AlertType.ERROR, result.message());
                }
                // Re-enable register button
                if (registerButton != null) {
                    registerButton.setDisable(false);
                    registerButton.setText("Register");
                }
            });
        });

        registerTask.setOnFailed(e -> {
            LOGGER.error("Registration task failed", registerTask.getException());
            Platform.runLater(() -> {
                showAlert(Alert.AlertType.ERROR, 
                    "Registration failed: " + 
                    (registerTask.getException() != null ? registerTask.getException().getMessage() : "Unknown error"));
                // Re-enable register button
                if (registerButton != null) {
                    registerButton.setDisable(false);
                    registerButton.setText("Register");
                }
            });
        });

        new Thread(registerTask).start();
    }

    @FXML
    private void switchToLogin() {
        MainApp.switchScene("/views/login.fxml");
    }

    private String text(TextField field) {
        return field != null && field.getText() != null ? field.getText().trim() : "";
    }

    private void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(type == Alert.AlertType.ERROR ? "Error" : "Info");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
