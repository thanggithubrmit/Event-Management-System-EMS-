package com.group3.ems.view_controllers;

/**
 * @author group3
 */

import com.group3.ems.MainApp;
import com.group3.ems.controllers.NotificationControllerAPI;
import com.group3.ems.models.enums.Role;
import com.group3.ems.utils.LocalStorageUtil;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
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
    @FXML
    private Label unreadBadgeLabel;
    @FXML
    private StackPane notificationBell;

    private final NotificationControllerAPI notificationControllerAPI = MainApp.getAppConfig().getNotificationControllerAPI();

    public void setRootViewController(RootViewController rootViewController) {
        this.rootViewController = rootViewController;
    }

    @FXML
    private void initialize() {
        refreshUserState();
        refreshUnreadBadgeAsync();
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
        // Keep unread badge in sync with auth state
        refreshUnreadBadgeAsync();
    }

    public void refreshUnreadBadgeAsync() {
        var ctxOpt = LocalStorageUtil.loadCurrentUser();
        boolean isLoggedIn = ctxOpt.isPresent() && ctxOpt.get().role() != null && ctxOpt.get().role() != Role.VISITOR;
        if (!isLoggedIn) {
            setUnreadBadge(0);
            if (notificationBell != null) {
                notificationBell.setVisible(false);
                notificationBell.setManaged(false);
            }
            return;
        }
        if (notificationBell != null) {
            notificationBell.setVisible(true);
            notificationBell.setManaged(true);
        }
        Task<Integer> t = new Task<>() {
            @Override
            protected Integer call() {
                try {
                    return notificationControllerAPI.getUnreadCountForCurrentUser();
                } catch (Exception e) {
                    return 0;
                }
            }
        };
        t.setOnSucceeded(e -> Platform.runLater(() -> setUnreadBadge(t.getValue() != null ? t.getValue() : 0)));
        t.setOnFailed(e -> Platform.runLater(() -> setUnreadBadge(0)));
        new Thread(t).start();
    }

    private void setUnreadBadge(int unreadCount) {
        if (unreadBadgeLabel == null) return;
        boolean show = unreadCount > 0;
        unreadBadgeLabel.setVisible(show);
        unreadBadgeLabel.setManaged(show);
        if (show) {
            unreadBadgeLabel.setText(String.valueOf(unreadCount));
        }
    }

    @FXML
    private void onNotificationsClicked() {
        if (rootViewController != null) {
            rootViewController.showNotifications();
        } else {
            RootViewController.setShowNotificationsOnInit(true);
            MainApp.switchScene("/views/root.fxml");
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


