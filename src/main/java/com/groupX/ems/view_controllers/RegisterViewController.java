package com.groupX.ems.view_controllers;

/**
 * @author 13
 */

import com.groupX.ems.MainApp;
import com.groupX.ems.controllers.AuthControllerAPI;
import com.groupX.ems.utils.ValidationUtil;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.time.LocalDate;

public class RegisterViewController {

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

        if (!ValidationUtil.isValidEmail(email)) {
            showAlert(Alert.AlertType.ERROR, "Please enter a valid email address.");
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

        try {
            AuthControllerAPI.LoginResult result = authControllerAPI.register(
                    fullName, dob, email, phone, username, password, role);

            if (result.success() && result.person() != null) {
                // Person person = result.person();
                // LocalStorageUtil.saveCurrentUser(person.getId(), person.getUsername(), result.role());
                MainApp.switchScene("/views/login.fxml");
            } else {
                showAlert(Alert.AlertType.ERROR, result.message());
            }
        } catch (Exception ex) {
            showAlert(Alert.AlertType.ERROR, ex.getMessage());
        }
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
