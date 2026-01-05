package com.group3.ems.view_controllers;

/**
 * @author group3
 */

import com.group3.ems.MainApp;
import com.group3.ems.models.enums.Role;
import com.group3.ems.utils.LocalStorageUtil;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.layout.HBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NavbarController {

    private static final Logger LOGGER = LoggerFactory.getLogger(NavbarController.class);
    private RootViewController rootViewController;

    @FXML
    private HBox anonymousBox;
    @FXML
    private HBox userBox;
    @FXML
    private MenuButton userMenuButton;
    @FXML
    private Label roleBadgeLabel;

    public void setRootViewController(RootViewController rootViewController) {
        this.rootViewController = rootViewController;
    }

    @FXML
    private void initialize() {
        refreshUserState();
    }

    public void refreshUserState() {
        var ctxOpt = LocalStorageUtil.loadCurrentUser();
        boolean isLoggedIn = ctxOpt.isPresent() && ctxOpt.get().role() != null && ctxOpt.get().role() != Role.VISITOR;

        if (anonymousBox != null) {
            anonymousBox.setVisible(!isLoggedIn);
            anonymousBox.setManaged(!isLoggedIn);
        }
        if (userBox != null) {
            userBox.setVisible(isLoggedIn);
            userBox.setManaged(isLoggedIn);
        }
        if (isLoggedIn && ctxOpt.isPresent()) {
            var ctx = ctxOpt.get();
            if (userMenuButton != null) {
                String display = (ctx.fullName() != null && !ctx.fullName().isBlank())
                        ? ctx.fullName()
                        : ctx.username();
                userMenuButton.setText(display != null ? display : "User");
            }
            if (roleBadgeLabel != null) {
                roleBadgeLabel.setText(ctx.role() != null ? ctx.role().name() : "");
            }
        }
    }

    @FXML
    private void onEventsClicked() {
        if (rootViewController != null) {
            rootViewController.showLandingView();
        } else {
            MainApp.switchScene("/views/root.fxml");
        }
    }

    @FXML
    private void onPresentersClicked() {
        LOGGER.info("Presenters clicked (placeholder)");
    }

    @FXML
    private void onAboutClicked() {
        LOGGER.info("About clicked (placeholder)");
    }

    @FXML
    private void onSignInClicked() {
        MainApp.switchScene("/views/login.fxml");
    }

    @FXML
    private void onRegisterClicked() {
        MainApp.switchScene("/views/register.fxml");
    }

    @FXML
    private void onMyProfileClicked() {
        if (rootViewController != null) {
            rootViewController.showPersonProfile();
        } else {
    
            RootViewController.setShowProfileOnInit(true);
            MainApp.switchScene("/views/root.fxml");
        }
    }

    @FXML
    private void onMyDashboardClicked() {
        Role role = LocalStorageUtil.getCurrentRoleOrAnonymous();
        if (rootViewController != null) {
            if (role == Role.SYSTEM_ADMIN) {
                rootViewController.showSystemAdminDashboard();
                return;
            } else if (role == Role.EVENT_ADMIN) {
                rootViewController.showEventAdminDashboard();
                return;
            }
        }
        String fxml = switch (role) {
            case ATTENDEE -> "/views/attendee-dashboard.fxml";
            case PRESENTER -> "/views/presenter-dashboard.fxml";
            case EVENT_ADMIN, SYSTEM_ADMIN -> "/views/root.fxml";
            default -> "/views/root.fxml";
        };
        MainApp.switchScene(fxml);
    }

    @FXML
    private void onLogoutClicked() {
        LocalStorageUtil.clearCurrentUser();
        refreshUserState();
        if (rootViewController != null) {
            rootViewController.showLandingView();
        } else {
            MainApp.switchScene("/views/root.fxml");
        }
    }

    @FXML
    private void onLogoClicked() {
        if (rootViewController != null) {
            rootViewController.showLandingView();
        } else {
            MainApp.switchScene("/views/root.fxml");
        }
    }
}


