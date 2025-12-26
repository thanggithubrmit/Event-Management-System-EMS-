package com.groupX.ems.view_controllers.systemadmin;

/**
 * @author 13
 */

import com.groupX.ems.controllers.SystemAdminController;
import com.groupX.ems.models.AuditLog;
import com.groupX.ems.models.Person;
import com.groupX.ems.models.enums.Role;
import com.groupX.ems.utils.LocalStorageUtil;
import com.groupX.ems.view_models.UserProfileViewModel;
import javafx.collections.FXCollections;
import javafx.scene.control.Alert;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.StringConverter;

import java.util.List;
import java.util.Objects;

public class SysUsersTabHelper {

    private final SystemAdminController controller;

    private final ComboBox<Role> userRoleFilterComboBox;
    private final TextField userSearchField;
    private final TableView<UserProfileViewModel> usersTableView;
    private final TableColumn<UserProfileViewModel, Long> userIdCol;
    private final TableColumn<UserProfileViewModel, String> userFullNameCol;
    private final TableColumn<UserProfileViewModel, String> userUsernameCol;
    private final TableColumn<UserProfileViewModel, String> userEmailCol;
    private final TableColumn<UserProfileViewModel, String> userRoleCol;
    private final javafx.scene.control.Button viewDetailsButton;

    public SysUsersTabHelper(SystemAdminController controller,
                             ComboBox<Role> userRoleFilterComboBox,
                             TextField userSearchField,
                             TableView<UserProfileViewModel> usersTableView,
                             TableColumn<UserProfileViewModel, Long> userIdCol,
                             TableColumn<UserProfileViewModel, String> userFullNameCol,
                             TableColumn<UserProfileViewModel, String> userUsernameCol,
                             TableColumn<UserProfileViewModel, String> userEmailCol,
                             TableColumn<UserProfileViewModel, String> userRoleCol,
                             javafx.scene.control.Button viewDetailsButton) {
        this.controller = Objects.requireNonNull(controller);
        this.userRoleFilterComboBox = userRoleFilterComboBox;
        this.userSearchField = userSearchField;
        this.usersTableView = usersTableView;
        this.userIdCol = userIdCol;
        this.userFullNameCol = userFullNameCol;
        this.userUsernameCol = userUsernameCol;
        this.userEmailCol = userEmailCol;
        this.userRoleCol = userRoleCol;
        this.viewDetailsButton = viewDetailsButton;
    }

    public void init() {
        if (userRoleFilterComboBox != null) {
            userRoleFilterComboBox.setItems(FXCollections.observableArrayList(
                    Role.ATTENDEE, Role.PRESENTER, Role.EVENT_ADMIN, Role.SYSTEM_ADMIN));
            userRoleFilterComboBox.setConverter(new StringConverter<Role>() {
                @Override
                public String toString(Role role) {
                    return role != null ? role.name() : "";
                }

                @Override
                public Role fromString(String string) {
                    return null;
                }
            });
        }

        if (userIdCol != null) userIdCol.setCellValueFactory(new PropertyValueFactory<>("personId"));
        if (userFullNameCol != null) userFullNameCol.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        if (userUsernameCol != null) {
            // UserProfileViewModel doesn't have username field, show empty string
            userUsernameCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(""));
        }
        if (userEmailCol != null) userEmailCol.setCellValueFactory(new PropertyValueFactory<>("email"));
        if (userRoleCol != null) userRoleCol.setCellValueFactory(c -> {
            Role role = c.getValue().getRole();
            return new javafx.beans.property.SimpleStringProperty(role != null ? role.name() : "");
        });

        refresh();
    }

    public void refresh() {
        loadUsers();
    }

    public void loadUsers() {
        if (controller == null || usersTableView == null) return;
        
        Role filterRole = userRoleFilterComboBox != null ? userRoleFilterComboBox.getValue() : null;
        List<UserProfileViewModel> users = filterRole != null 
                ? controller.loadUsersByRole(filterRole)
                : controller.loadAllUsers();
        
        String searchText = userSearchField != null ? userSearchField.getText() : null;
        if (searchText != null && !searchText.trim().isEmpty()) {
            String lower = searchText.toLowerCase();
            users = users.stream()
                    .filter(u -> (u.getFullName() != null && u.getFullName().toLowerCase().contains(lower))
                            || (u.getEmail() != null && u.getEmail().toLowerCase().contains(lower)))
                    .toList();
        }
        
        usersTableView.setItems(FXCollections.observableArrayList(users));
    }

    public void onViewDetailsClicked() {
        UserProfileViewModel selected = usersTableView != null ? usersTableView.getSelectionModel().getSelectedItem() : null;
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a user").showAndWait();
            return;
        }

        var personOpt = controller.getPersonById(selected.getPersonId());
        if (personOpt.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "User not found").showAndWait();
            return;
        }

        Person person = personOpt.get();
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("User Details");
        alert.setHeaderText("Details for: " + person.getFullName());

        StringBuilder content = new StringBuilder();
        content.append("Person ID: ").append(person.getId()).append("\n");
        content.append("Full Name: ").append(person.getFullName() != null ? person.getFullName() : "N/A").append("\n");
        content.append("Username: ").append(person.getUsername() != null ? person.getUsername() : "N/A").append("\n");
        content.append("Email: ").append(person.getEmail() != null ? person.getEmail() : "N/A").append("\n");
        content.append("Phone: ").append(person.getPhone() != null ? person.getPhone() : "N/A").append("\n");
        content.append("Date of Birth: ").append(person.getDob() != null ? person.getDob().toString() : "N/A").append("\n");
        content.append("Role: ").append(person.getRole() != null ? person.getRole().name() : "N/A").append("\n");

        // Add recent audit log actions for this user (last 5)
        try {
            List<AuditLog> recentLogs = controller.getRecentAuditLogsForUser(person.getId(), 5);
            if (!recentLogs.isEmpty()) {
                content.append("\n--- Recent Activity (Last 5 actions) ---\n");
                for (AuditLog log : recentLogs) {
                    content.append("- ").append(log.getActionType()).append(" on ").append(log.getEntityType())
                            .append(" (ID: ").append(log.getEntityId()).append(") at ")
                            .append(log.getCreatedAt() != null ? log.getCreatedAt().format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME) : "N/A")
                            .append("\n");
                }
            }
        } catch (Exception e) {
            // Silently fail - recent activity is optional
        }

        alert.setContentText(content.toString());
        alert.setResizable(true);
        alert.getDialogPane().setPrefWidth(500);
        alert.showAndWait();
    }

    public void onChangeRoleClicked() {
        UserProfileViewModel selected = usersTableView != null ? usersTableView.getSelectionModel().getSelectedItem() : null;
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a user").showAndWait();
            return;
        }

        // Show dialog to change role
        ChoiceDialog<Role> dialog = new ChoiceDialog<>(selected.getRole(),
                Role.ATTENDEE, Role.PRESENTER, Role.EVENT_ADMIN, Role.SYSTEM_ADMIN);
        dialog.setTitle("Change User Role");
        dialog.setHeaderText("Select new role for " + selected.getFullName());
        dialog.setContentText("Role:");

        Role newRole = dialog.showAndWait().orElse(null);
        if (newRole != null && newRole != selected.getRole()) {
            try {
                var currentUser = LocalStorageUtil.loadCurrentUser();
                long adminId = currentUser.map(c -> c.personId()).orElse(0L);
                controller.changeUserRole(selected.getPersonId(), newRole, adminId);
                new Alert(Alert.AlertType.INFORMATION, "Role updated successfully").showAndWait();
                loadUsers();
            } catch (Exception e) {
                new Alert(Alert.AlertType.ERROR, "Failed to change role: " + e.getMessage()).showAndWait();
            }
        }
    }

    public void onClearFilters() {
        if (userRoleFilterComboBox != null) userRoleFilterComboBox.getSelectionModel().clearSelection();
        if (userSearchField != null) userSearchField.clear();
        loadUsers();
    }
}

