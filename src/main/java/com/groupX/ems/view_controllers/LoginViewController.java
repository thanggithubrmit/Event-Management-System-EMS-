package com.groupX.ems.view_controllers;

/**
 * @author 13
 */

import com.groupX.ems.MainApp;
import com.groupX.ems.config.AppConfig;
import com.groupX.ems.controllers.AuthControllerAPI;
import com.groupX.ems.models.Person;
import com.groupX.ems.models.enums.Role;
import com.groupX.ems.utils.LocalStorageUtil;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class LoginViewController {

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

        AuthControllerAPI.LoginResult result = authControllerAPI.login(username, password);
        if (result.success() && result.person() != null) {
            Person person = result.person();
            LocalStorageUtil.saveCurrentUser(person.getId(), person.getUsername(), result.role());
            switchToDashboard(result.role());
        } else {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Login failed");
            alert.setHeaderText(null);
            alert.setContentText(result.message());
            alert.showAndWait();
        }
    }

    @FXML
    private void switchToRegister() {
        MainApp.switchScene("/views/register.fxml");
    }

    @FXML
    private void backToMainDashboard() {
        MainApp.switchScene("/views/main_dashboard.fxml");
    }

    private void switchToDashboard(Role role) {
        String fxml = switch (role) {
            case ATTENDEE -> "/views/attendee-dashboard.fxml";
            case PRESENTER -> "/views/presenter-dashboard.fxml";
            case EVENT_ADMIN -> "/views/event-admin-dashboard.fxml";
            case SYSTEM_ADMIN -> "/views/system-admin-dashboard.fxml";
            default -> "/views/main_dashboard.fxml";
        };
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
            loader.setControllerFactory(clazz -> new AppConfig().createController(clazz));
            Scene scene = new Scene(loader.load());
            scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());
            Stage stage = (Stage) loginButton.getScene().getWindow();
            stage.setScene(scene);
        } catch (Exception e) {
            // Fallback to main dashboard
            MainApp.switchScene("/views/main_dashboard.fxml");
        }
    }
}