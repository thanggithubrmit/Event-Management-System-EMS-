package com.group3.ems.view_controllers.systemadmin;

/**
 * @author group3
 */

import com.group3.ems.controllers.SystemAdminController;
import com.group3.ems.models.Person;
import com.group3.ems.models.enums.Role;
import com.group3.ems.repositories.CheckConstraintViolationException;
import com.group3.ems.repositories.ForeignKeyViolationException;
import com.group3.ems.repositories.UniqueConstraintViolationException;
import com.group3.ems.utils.LocalStorageUtil;
import com.group3.ems.utils.ValidationUtil;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class SysPersonsTabHelper {

    private static final Logger LOGGER = LoggerFactory.getLogger(SysPersonsTabHelper.class);
    private static final LocalDate MIN_DOB = LocalDate.of(1900, 1, 1);

    private final SystemAdminController controller;
    private boolean isLoaded = false;
    private final TableView<Person> personsTableView;
    private final TableColumn<Person, Long> personIdCol;
    private final TableColumn<Person, String> personNameCol;
    private final TableColumn<Person, String> personUsernameCol;
    private final TableColumn<Person, String> personEmailCol;
    private final TableColumn<Person, String> personRoleCol;
    private final TextField searchField;
    private final ComboBox<Role> roleFilterComboBox;
    private final Button searchButton;
    private final Button clearFiltersButton;
    private final Button refreshButton;
    private final Button createButton;
    private final Button editButton;
    private final Button deleteButton;

    public SysPersonsTabHelper(SystemAdminController controller,
                               TableView<Person> personsTableView,
                               TableColumn<Person, Long> personIdCol,
                               TableColumn<Person, String> personNameCol,
                               TableColumn<Person, String> personUsernameCol,
                               TableColumn<Person, String> personEmailCol,
                               TableColumn<Person, String> personRoleCol,
                               TextField searchField,
                               ComboBox<Role> roleFilterComboBox,
                               Button searchButton,
                               Button clearFiltersButton,
                               Button refreshButton,
                               Button createButton,
                               Button editButton,
                               Button deleteButton) {
        this.controller = Objects.requireNonNull(controller);
        this.personsTableView = personsTableView;
        this.personIdCol = personIdCol;
        this.personNameCol = personNameCol;
        this.personUsernameCol = personUsernameCol;
        this.personEmailCol = personEmailCol;
        this.personRoleCol = personRoleCol;
        this.searchField = searchField;
        this.roleFilterComboBox = roleFilterComboBox;
        this.searchButton = searchButton;
        this.clearFiltersButton = clearFiltersButton;
        this.refreshButton = refreshButton;
        this.createButton = createButton;
        this.editButton = editButton;
        this.deleteButton = deleteButton;
    }

    public void init() {
        setupTable();
        setupFilters();
        setupButtons();
        // Don't refresh here - will be called async when tab is selected
    }

    public boolean isLoaded() {
        return isLoaded;
    }

    private void setupTable() {
        if (personIdCol != null) {
            personIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
            personIdCol.setSortable(true);
        }
        if (personNameCol != null) {
            personNameCol.setCellValueFactory(new PropertyValueFactory<>("fullName"));
            personNameCol.setSortable(true);
        }
        if (personUsernameCol != null) {
            personUsernameCol.setCellValueFactory(new PropertyValueFactory<>("username"));
            personUsernameCol.setSortable(true);
        }
        if (personEmailCol != null) {
            personEmailCol.setCellValueFactory(new PropertyValueFactory<>("email"));
            personEmailCol.setSortable(true);
        }
        if (personRoleCol != null) {
            personRoleCol.setCellValueFactory(c -> {
                Role role = c.getValue().getRole();
                return new javafx.beans.property.SimpleStringProperty(role != null ? role.name() : "");
            });
            personRoleCol.setSortable(true);
        }
        if (personsTableView != null) {
            personsTableView.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        }
    }

    private void setupFilters() {
        if (roleFilterComboBox != null) {
            roleFilterComboBox.getItems().addAll(Role.ATTENDEE, Role.PRESENTER, Role.EVENT_ADMIN, Role.SYSTEM_ADMIN);
            roleFilterComboBox.setPromptText("All Roles");
        }
    }

    private void setupButtons() {
        if (searchButton != null) {
            searchButton.setOnAction(e -> applyFilters());
        }
        if (clearFiltersButton != null) {
            clearFiltersButton.setOnAction(e -> clearFilters());
        }
        if (refreshButton != null) {
            refreshButton.setOnAction(e -> refresh());
        }
        if (createButton != null) {
            createButton.setOnAction(e -> onCreateClicked());
        }
        if (editButton != null) {
            editButton.setOnAction(e -> onEditClicked());
        }
        if (deleteButton != null) {
            deleteButton.setOnAction(e -> onDeleteClicked());
        }
    }

    public void refreshAsync() {
        if (controller == null || personsTableView == null) return;

        Task<List<Person>> task = new Task<List<Person>>() {
            @Override
            protected List<Person> call() throws Exception {
                return controller.findAllPersons();
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    personsTableView.setItems(FXCollections.observableArrayList(getValue()));
                    isLoaded = true;
                });
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to refresh persons", getException());
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR, 
                        "Failed to load persons: " + getException().getMessage()).showAndWait();
                });
            }
        };

        new Thread(task).start();
    }

    public void refresh() {
        // Keep synchronous version but delegate to async
        refreshAsync();
    }

    public void applyFilters() {
        if (controller == null || personsTableView == null) return;
        String searchText = searchField != null ? searchField.getText() : null;
        Role role = roleFilterComboBox != null ? roleFilterComboBox.getValue() : null;

        Task<List<Person>> task = new Task<List<Person>>() {
            @Override
            protected List<Person> call() throws Exception {
                return controller.filterPersons(searchText, role);
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    personsTableView.setItems(FXCollections.observableArrayList(getValue()));
                });
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to filter persons", getException());
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR, 
                        "Failed to filter persons: " + getException().getMessage()).showAndWait();
                });
            }
        };

        new Thread(task).start();
    }

    public void clearFilters() {
        if (searchField != null) searchField.clear();
        if (roleFilterComboBox != null) roleFilterComboBox.getSelectionModel().clearSelection();
        refreshAsync();
    }

    private long getCurrentAdminId() {
        return LocalStorageUtil.loadCurrentUser()
                .map(u -> u.personId())
                .orElseThrow(() -> new IllegalStateException("No logged-in user"));
    }

    private void onCreateClicked() {
        Dialog<Person> dialog = new Dialog<>();
        dialog.setTitle("Create Person");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField fullNameField = new TextField();
        DatePicker dobPicker = new DatePicker();
        TextField emailField = new TextField();
        TextField phoneField = new TextField();
        TextField usernameField = new TextField();
        TextField passwordField = new TextField();
        passwordField.setPromptText("Leave blank to generate");
        ComboBox<Role> roleComboBox = new ComboBox<>(FXCollections.observableArrayList(
                Role.ATTENDEE, Role.PRESENTER, Role.EVENT_ADMIN, Role.SYSTEM_ADMIN));

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Full Name:"), fullNameField);
        grid.addRow(1, new Label("Date of Birth:"), dobPicker);
        grid.addRow(2, new Label("Email:"), emailField);
        grid.addRow(3, new Label("Phone:"), phoneField);
        grid.addRow(4, new Label("Username:"), usernameField);
        grid.addRow(5, new Label("Password:"), passwordField);
        grid.addRow(6, new Label("Role:"), roleComboBox);
        dialog.getDialogPane().setContent(grid);

        roleComboBox.getSelectionModel().selectFirst();

        Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            if (fullNameField.getText().trim().isBlank()) {
                new Alert(Alert.AlertType.WARNING, "Full name is required").showAndWait();
                e.consume();
                return;
            }
            if (dobPicker.getValue() == null) {
                new Alert(Alert.AlertType.WARNING, "Date of birth is required").showAndWait();
                e.consume();
                return;
            }
            LocalDate dob = dobPicker.getValue();
            if (dob.isAfter(LocalDate.now())) {
                new Alert(Alert.AlertType.WARNING, "Date of birth cannot be in the future").showAndWait();
                e.consume();
                return;
            }
            if (dob.isBefore(MIN_DOB)) {
                new Alert(Alert.AlertType.WARNING, "Date of birth must be on or after " + MIN_DOB).showAndWait();
                e.consume();
                return;
            }
            String email = emailField.getText().trim();
            if (email.isBlank() || !ValidationUtil.isValidEmail(email)) {
                new Alert(Alert.AlertType.WARNING, "Invalid email format").showAndWait();
                e.consume();
                return;
            }
            String username = usernameField.getText().trim();
            if (!ValidationUtil.isValidUsername(username)) {
                new Alert(Alert.AlertType.WARNING, "Username must be 3-50 characters and contain only letters, numbers, or underscore").showAndWait();
                e.consume();
                return;
            }
            String phone = phoneField.getText().trim();
            if (!phone.isBlank() && !ValidationUtil.isValidPhone(phone)) {
                new Alert(Alert.AlertType.WARNING, "Invalid phone format").showAndWait();
                e.consume();
                return;
            }
            if (roleComboBox.getValue() == null) {
                new Alert(Alert.AlertType.WARNING, "Role is required").showAndWait();
                e.consume();
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            try {
                String passwordHash = passwordField.getText().trim().isBlank()
                        ? "default" // In real app, generate secure hash
                        : passwordField.getText().trim();
                SystemAdminController.PersonForm form = new SystemAdminController.PersonForm(
                        0, fullNameField.getText().trim(), dobPicker.getValue(),
                        emailField.getText().trim(), phoneField.getText().trim(),
                        usernameField.getText().trim(), passwordHash, roleComboBox.getValue());
                controller.createPersonWithRole(form, roleComboBox.getValue(), getCurrentAdminId());
                refresh();
                new Alert(Alert.AlertType.INFORMATION, "Person created successfully").showAndWait();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Error creating person: " + friendlyMessage(ex)).showAndWait();
            }
            return null;
        });

        dialog.showAndWait();
    }

    private void onEditClicked() {
        Person selected = personsTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a person to edit").showAndWait();
            return;
        }

        Dialog<Person> dialog = new Dialog<>();
        dialog.setTitle("Edit Person");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField fullNameField = new TextField(selected.getFullName());
        DatePicker dobPicker = new DatePicker(selected.getDob());
        TextField emailField = new TextField(selected.getEmail());
        TextField phoneField = new TextField(selected.getPhone());
        TextField usernameField = new TextField(selected.getUsername());
        usernameField.setEditable(false);
        ComboBox<Role> roleComboBox = new ComboBox<>(FXCollections.observableArrayList(
                Role.ATTENDEE, Role.PRESENTER, Role.EVENT_ADMIN, Role.SYSTEM_ADMIN));
        roleComboBox.getSelectionModel().select(selected.getRole());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Full Name:"), fullNameField);
        grid.addRow(1, new Label("Date of Birth:"), dobPicker);
        grid.addRow(2, new Label("Email:"), emailField);
        grid.addRow(3, new Label("Phone:"), phoneField);
        grid.addRow(4, new Label("Username:"), usernameField);
        grid.addRow(5, new Label("Role:"), roleComboBox);
        dialog.getDialogPane().setContent(grid);

        Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            if (fullNameField.getText().trim().isBlank()) {
                new Alert(Alert.AlertType.WARNING, "Full name is required").showAndWait();
                e.consume();
                return;
            }
            if (dobPicker.getValue() == null) {
                new Alert(Alert.AlertType.WARNING, "Date of birth is required").showAndWait();
                e.consume();
                return;
            }
            LocalDate dob = dobPicker.getValue();
            if (dob.isAfter(LocalDate.now())) {
                new Alert(Alert.AlertType.WARNING, "Date of birth cannot be in the future").showAndWait();
                e.consume();
                return;
            }
            if (dob.isBefore(MIN_DOB)) {
                new Alert(Alert.AlertType.WARNING, "Date of birth must be on or after " + MIN_DOB).showAndWait();
                e.consume();
                return;
            }
            String email = emailField.getText().trim();
            if (email.isBlank() || !ValidationUtil.isValidEmail(email)) {
                new Alert(Alert.AlertType.WARNING, "Invalid email format").showAndWait();
                e.consume();
                return;
            }
            String phone = phoneField.getText().trim();
            if (!phone.isBlank() && !ValidationUtil.isValidPhone(phone)) {
                new Alert(Alert.AlertType.WARNING, "Invalid phone format").showAndWait();
                e.consume();
                return;
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            try {
                SystemAdminController.PersonForm form = new SystemAdminController.PersonForm(
                        selected.getId(), fullNameField.getText().trim(), dobPicker.getValue(),
                        emailField.getText().trim(), phoneField.getText().trim(),
                        usernameField.getText().trim(), null, roleComboBox.getValue());
                controller.updatePerson(form, getCurrentAdminId());
                refresh();
                new Alert(Alert.AlertType.INFORMATION, "Person updated successfully").showAndWait();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Error updating person: " + friendlyMessage(ex)).showAndWait();
            }
            return null;
        });

        dialog.showAndWait();
    }

    private void onDeleteClicked() {
        Person selected = personsTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a person to delete").showAndWait();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText("Delete Person");
        confirm.setContentText("Are you sure you want to delete person ID " + selected.getId() + " (" + selected.getFullName() + ")?\n" +
                "This action cannot be undone and may affect related records.");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                controller.deletePerson(selected.getId(), getCurrentAdminId());
                refresh();
                new Alert(Alert.AlertType.INFORMATION, "Person deleted successfully").showAndWait();
            } catch (Exception ex) {
                String msg = ex.getMessage();
                if (msg != null && msg.toLowerCase().contains("foreign key") || msg.toLowerCase().contains("constraint")) {
                    new Alert(Alert.AlertType.ERROR, "Cannot delete person: related records exist. Consider using status CANCELLED instead if supported.").showAndWait();
                } else {
                    new Alert(Alert.AlertType.ERROR, "Error deleting person: " + msg).showAndWait();
                }
            }
        }
    }

    private String friendlyMessage(Exception e) {
        if (e == null) return "Operation failed";
        if (e instanceof UniqueConstraintViolationException u) {
            String c = u.getConstraintName() != null ? u.getConstraintName().toLowerCase() : "";
            if (c.contains("username")) return "Username already exists.";
            if (c.contains("email")) return "Email already exists.";
            return "Duplicate value already exists.";
        }
        if (e instanceof CheckConstraintViolationException) {
            return "Invalid input value (failed validation rules).";
        }
        if (e instanceof ForeignKeyViolationException) {
            return "Invalid reference (related record not found).";
        }
        String msg = e.getMessage();
        return (msg == null || msg.isBlank()) ? "Operation failed" : msg;
    }
}

