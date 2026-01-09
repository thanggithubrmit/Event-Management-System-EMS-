package com.group3.ems.view_controllers;

/**
 * @author group3
 */

import com.group3.ems.MainApp;
import com.group3.ems.models.enums.Role;
import com.group3.ems.utils.LocalStorageUtil;
import com.group3.ems.view_models.EventViewModel;
import com.group3.ems.view_models.PresenterViewModel;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;

public class RootViewController {

    private static volatile boolean shouldShowProfileOnInit = false;
    private static volatile boolean shouldShowNotificationsOnInit = false;

    @FXML
    private StackPane contentStack;

    @FXML
    private NavbarController navbarController;

    @FXML
    public void initialize() {
        if (navbarController != null) {
            navbarController.setRootViewController(this);
            navbarController.refreshUserState();
        }
        
        // Check if we should show profile page (navigated from standalone dashboard)
        if (shouldShowProfileOnInit) {
            shouldShowProfileOnInit = false;
            showPersonProfile();
            return;
        }

        // Check if we should show notifications page (navigated from standalone dashboard)
        if (shouldShowNotificationsOnInit) {
            shouldShowNotificationsOnInit = false;
            showNotifications();
            return;
        }
        
        Role role = LocalStorageUtil.getCurrentRoleOrAnonymous();
        if (role == Role.SYSTEM_ADMIN) {
            showSystemAdminDashboard();
        } else if (role == Role.EVENT_ADMIN) {
            showEventAdminDashboard();
        } else {
            showLandingView();
        }
    }

    public static void setShowProfileOnInit(boolean value) {
        shouldShowProfileOnInit = value;
    }

    public static void setShowNotificationsOnInit(boolean value) {
        shouldShowNotificationsOnInit = value;
    }

    public void showLandingView() {
        setContent(loadWithController("/views/landing_view.fxml", () -> new LandingViewController(this)));
    }

    public void showNotifications() {
        setContent(loadWithController("/views/notifications.fxml", () -> new NotificationViewController(this)));
    }

    public void showEventDetail(EventViewModel event) {
        setContent(loadWithController("/views/event_detail.fxml", () -> {
            EventDetailViewController c = new EventDetailViewController(this);
            c.setEvent(event);
            return c;
        }));
    }

    public void showPresenterProfile(PresenterViewModel presenter) {
        setContent(loadWithController("/views/presenter_profile.fxml", () -> {
            PresenterProfileViewController c = new PresenterProfileViewController(this);
            c.setPresenter(presenter);
            return c;
        }));
    }

    public void showPersonProfile() {
        try {
            FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("/views/person_profile.fxml"));
            loader.setControllerFactory(clazz -> new PersonProfileViewController(this));
            Node node = loader.load();
            setContent(node);
            PersonProfileViewController controller = loader.getController();
            if (controller != null) {
                controller.loadCurrentUserProfile();
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load person profile view", e);
        }
    }

    public void showEventAdminDashboard() {
        setContent(loadWithController("/views/event_admin_dashboard.fxml",
                () -> new EventAdminDashboardController(this, MainApp.getAppConfig().getEventAdminController())));
    }

    public void showSystemAdminDashboard() {
        setContent(loadWithController("/views/system_admin_dashboard.fxml",
                () -> new SystemAdminDashboardController(this, MainApp.getAppConfig().getSystemAdminController())));
    }

    public void refreshNavbar() {
        if (navbarController != null) {
            navbarController.refreshUserState();
        }
    }

    private void setContent(Node node) {
        if (contentStack != null) {
            contentStack.getChildren().setAll(node);
        }
        // keep navbar state/badge fresh on navigation
        if (navbarController != null) {
            navbarController.refreshUserState();
            navbarController.refreshUnreadBadgeAsync();
        }
    }

    private Node loadWithController(String resourcePath, ControllerSupplier supplier) {
        try {
            FXMLLoader loader = new FXMLLoader(MainApp.class.getResource(resourcePath));
            loader.setControllerFactory(clazz -> supplier.get());
            return loader.load();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load view: " + resourcePath, e);
        }
    }

    @FunctionalInterface
    private interface ControllerSupplier {
        Object get();
    }
}


