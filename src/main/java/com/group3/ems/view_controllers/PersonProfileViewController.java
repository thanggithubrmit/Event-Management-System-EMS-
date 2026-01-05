package com.group3.ems.view_controllers;

/**
 * @author group3
 */

import com.group3.ems.MainApp;
import com.group3.ems.controllers.PersonControllerAPI;
import com.group3.ems.controllers.PresenterControllerAPI;
import com.group3.ems.models.Person;
import com.group3.ems.models.Presenter;
import com.group3.ems.models.enums.PresenterRole;
import com.group3.ems.models.enums.Role;
import com.group3.ems.utils.LocalStorageUtil;
import com.group3.ems.utils.ValidationUtil;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
// import javafx.scene.control.TitledPane; // Removed
import javafx.scene.layout.VBox; // Added
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import org.mindrot.jbcrypt.BCrypt;

public class PersonProfileViewController {

    @FXML
    private Label roleBadgeLabel;
    @FXML
    private ImageView avatarImageView;
    @FXML
    private Label nameLabel;
    @FXML
    private Label usernameLabel;
    @FXML
    private Label emailSummaryLabel;
    @FXML
    private Label quickStatsLabel;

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
    private PasswordField currentPasswordField;
    @FXML
    private PasswordField newPasswordField;
    @FXML
    private PasswordField confirmNewPasswordField;

    // CHANGED: From TitledPane to VBox to match the new FXML
    @FXML
    private VBox roleSpecificPane;
    
    @FXML
    private Label roleSpecificHintLabel;
    @FXML
    private TextField expertiseField;
    @FXML
    private TextArea bioArea;
    @FXML
    private CheckBox notificationsCheckBox;
    @FXML
    private TextField preferredEventTypesField;

    @FXML
    private Button saveButton;
    @FXML
    private Button cancelButton;

    private final RootViewController root;
    private final PersonControllerAPI personControllerAPI;
    private final PresenterControllerAPI presenterControllerAPI;

    private Long personId;
    private Role role;
    private Person loadedPerson;
    private Presenter loadedPresenter;

    public PersonProfileViewController(RootViewController root) {
        this.root = root;
        this.personControllerAPI = MainApp.getAppConfig().getPersonControllerAPI();
        this.presenterControllerAPI = MainApp.getAppConfig().getPresenterControllerAPI();
    }

    @FXML
    public void initialize() {
        if (usernameField != null) {
            usernameField.setDisable(true);
        }
        loadPersonImage();
    }

    public void loadCurrentUserProfile() {
        var ctxOpt = LocalStorageUtil.loadCurrentUser();
        if (ctxOpt.isEmpty() || ctxOpt.get().personId() <= 0) {
            this.personId = null;
            this.role = Role.VISITOR;
            showError("Not logged in", "Please sign in to view your profile.");
            if (root != null) root.showLandingView();
            return;
        }

        var ctx = ctxOpt.get();
        this.personId = ctx.personId();
        this.role = ctx.role() != null ? ctx.role() : Role.VISITOR;

        PersonControllerAPI.PersonResult result = personControllerAPI.loadUserDetails(personId);
        if (!result.success() || result.person() == null) {
            showError("Profile load failed", result.message());
            return;
        }
        this.loadedPerson = result.person();

        // Optional presenter role fields
        this.loadedPresenter = null;
        if (role == Role.PRESENTER) {
            presenterControllerAPI.findById(personId).ifPresent(p -> this.loadedPresenter = p);
        }

        populateFromModels();
    }

    @FXML
    private void onSaveClicked() {
        if (loadedPerson == null || personId == null) {
            showError("Cannot save", "No profile loaded.");
            return;
        }
        String newFullName = safe(fullNameField != null ? fullNameField.getText() : null).trim();
        if (newFullName.isBlank()) {
            showError("Validation", "Full name must not be blank.");
            return;
        }

        String email = safe(emailField != null ? emailField.getText() : null).trim();
        if (!email.isBlank() && !ValidationUtil.isValidEmail(email)) {
            showError("Validation", "Email is not valid.");
            return;
        }
        String phone = safe(phoneField != null ? phoneField.getText() : null).trim();
        if (!phone.isBlank() && !ValidationUtil.isValidPhone(phone)) {
            showError("Validation", "Phone is not valid (min 8 characters).");
            return;
        }

        loadedPerson.setFullName(newFullName);
        loadedPerson.setDob(dobPicker != null ? dobPicker.getValue() : null);
        loadedPerson.setEmail(email);
        loadedPerson.setPhone(phone);
        loadedPerson.setUsername(safe(usernameField != null ? usernameField.getText() : loadedPerson.getUsername()).trim());

        // Password change logic
        String currentPw = safe(currentPasswordField != null ? currentPasswordField.getText() : null);
        String newPw = safe(newPasswordField != null ? newPasswordField.getText() : null);
        String confirmPw = safe(confirmNewPasswordField != null ? confirmNewPasswordField.getText() : null);
        boolean wantsPasswordChange = !currentPw.isBlank() || !newPw.isBlank() || !confirmPw.isBlank();
        
        if (wantsPasswordChange) {
            if (currentPw.isBlank() || newPw.isBlank() || confirmPw.isBlank()) {
                showError("Validation", "To change password, fill Current/New/Confirm password fields.");
                return;
            }
            if (loadedPerson.getPasswordHash() == null || loadedPerson.getPasswordHash().isBlank()) {
                showError("Password", "Current password cannot be verified.");
                return;
            }
            if (!BCrypt.checkpw(currentPw, loadedPerson.getPasswordHash())) {
                showError("Password", "Current password is incorrect.");
                return;
            }
            if (!ValidationUtil.isValidPassword(newPw)) {
                showError("Password", "New password must be 8-15 chars and include upper, lower, digit, and a special char.");
                return;
            }
            if (!newPw.equals(confirmPw)) {
                showError("Password", "New password and confirmation do not match.");
                return;
            }
            loadedPerson.setPasswordHash(BCrypt.hashpw(newPw, BCrypt.gensalt()));
        }

        PersonControllerAPI.PersonResult updated = personControllerAPI.updateUser(loadedPerson);
        if (!updated.success() || updated.person() == null) {
            showError("Save failed", updated.message());
            return;
        }
        loadedPerson = updated.person();

        // Presenter-specific save
        if (role == Role.PRESENTER) {
            PresenterRole pr = parsePresenterRole(safe(expertiseField != null ? expertiseField.getText() : null));
            String bio = safe(bioArea != null ? bioArea.getText() : null);
            presenterControllerAPI.updatePresenterProfile(personId, bio, pr);
        }

        // Update local storage display name
        LocalStorageUtil.saveCurrentUser(personId, loadedPerson.getFullName(), loadedPerson.getUsername(), role, loadedPerson.getEmail());
        if (root != null) {
            root.refreshNavbar();
        }
        showInfo("Saved", "Profile updated successfully.");
        clearPasswordFields();
        populateFromModels();
    }

    @FXML
    private void onCancelClicked() {
        loadCurrentUserProfile();
        clearPasswordFields();
    }

    private void clearPasswordFields() {
        if (currentPasswordField != null) currentPasswordField.clear();
        if (newPasswordField != null) newPasswordField.clear();
        if (confirmNewPasswordField != null) confirmNewPasswordField.clear();
    }

    private void populateFromModels() {
        if (roleBadgeLabel != null) {
            roleBadgeLabel.setText(role != null ? role.name() : "");
        }

        String fullName = loadedPerson != null ? safe(loadedPerson.getFullName()) : "";
        String username = loadedPerson != null ? safe(loadedPerson.getUsername()) : "";
        String email = loadedPerson != null ? safe(loadedPerson.getEmail()) : "";

        if (nameLabel != null) nameLabel.setText(fullName.isBlank() ? "Unnamed" : fullName);
        if (usernameLabel != null) usernameLabel.setText(username.isBlank() ? "" : "@" + username);
        if (emailSummaryLabel != null) emailSummaryLabel.setText(email);
        if (quickStatsLabel != null) quickStatsLabel.setText("Stats: (placeholder)");

        if (fullNameField != null) fullNameField.setText(fullName);
        if (dobPicker != null) dobPicker.setValue(loadedPerson != null ? loadedPerson.getDob() : null);
        if (emailField != null) emailField.setText(email);
        if (phoneField != null) phoneField.setText(loadedPerson != null ? safe(loadedPerson.getPhone()) : "");
        if (usernameField != null) usernameField.setText(username);
        clearPasswordFields();

        configureRoleSpecificSection();
    }

    private void configureRoleSpecificSection() {
        boolean isPresenter = role == Role.PRESENTER;
        boolean isAttendee = role == Role.ATTENDEE;
        boolean isAdmin = role == Role.EVENT_ADMIN || role == Role.SYSTEM_ADMIN;

        // Manage visibility of VBox content (Since roleSpecificPane is just a container now)
        if (roleSpecificPane != null) {
             roleSpecificPane.setVisible(true); // Always visible, content changes
        }

        if (expertiseField != null) {
            expertiseField.setVisible(isPresenter);
            expertiseField.setManaged(isPresenter);
        }
        if (bioArea != null) {
            bioArea.setVisible(isPresenter);
            bioArea.setManaged(isPresenter);
        }
        if (notificationsCheckBox != null) {
            notificationsCheckBox.setVisible(isAttendee);
            notificationsCheckBox.setManaged(isAttendee);
        }
        if (preferredEventTypesField != null) {
            preferredEventTypesField.setVisible(isAttendee);
            preferredEventTypesField.setManaged(isAttendee);
        }

        if (roleSpecificHintLabel != null) {
            if (isPresenter) {
                roleSpecificHintLabel.setText("Presenter profile fields");
            } else if (isAttendee) {
                roleSpecificHintLabel.setText("Attendee preferences (stub)");
            } else if (isAdmin) {
                roleSpecificHintLabel.setText(role == Role.SYSTEM_ADMIN ? "System Administrator" : "Event Administrator");
            } else {
                roleSpecificHintLabel.setText("Role details");
            }
        }

        if (isPresenter) {
            PresenterRole pr = loadedPresenter != null ? loadedPresenter.getPresenterRole() : PresenterRole.OTHER;
            if (expertiseField != null) expertiseField.setText(pr != null ? pr.name() : "");
            if (bioArea != null) bioArea.setText(loadedPresenter != null ? safe(loadedPresenter.getBio()) : "");
        }
        if (isAttendee) {
            if (notificationsCheckBox != null) notificationsCheckBox.setSelected(true);
            if (preferredEventTypesField != null) preferredEventTypesField.setText("");
        }
    }

    private PresenterRole parsePresenterRole(String text) {
        if (text == null || text.isBlank()) return PresenterRole.OTHER;
        try {
            return PresenterRole.valueOf(text.trim().toUpperCase().replace(' ', '_'));
        } catch (Exception e) {
            return PresenterRole.OTHER;
        }
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private String safe(String v) {
        return v == null ? "" : v;
    }

    private void loadPersonImage() {
        if (avatarImageView == null) return;
        
        // Try person.jpeg first, then fallback to default-user.png
        String[] imagePaths = {
            "/images/person.jpeg",
            "images/person.jpeg",
            "/images/default-user.png",
            "images/default-user.png"
        };
        
        for (String path : imagePaths) {
            try (var is = getClass().getResourceAsStream(path)) {
                if (is != null) {
                    Image img = new Image(is);
                    if (!img.isError()) {
                        avatarImageView.setImage(img);
                        return;
                    }
                }
            } catch (Exception e) {
                // Try next path
            }
        }
        
        // Final fallback using ClassLoader
        try (var is = Thread.currentThread().getContextClassLoader().getResourceAsStream("images/person.jpeg")) {
            if (is != null) {
                Image img = new Image(is);
                if (!img.isError()) {
                    avatarImageView.setImage(img);
                    return;
                }
            }
        } catch (Exception e) {
            // Ignore
        }
        
        // Last resort: default-user.png via ClassLoader
        try (var is = Thread.currentThread().getContextClassLoader().getResourceAsStream("images/default-user.png")) {
            if (is != null) {
                avatarImageView.setImage(new Image(is));
            }
        } catch (Exception e) {
            // Ignore
        }
    }
}