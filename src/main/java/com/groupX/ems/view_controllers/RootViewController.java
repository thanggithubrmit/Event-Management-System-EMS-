package com.groupX.ems.view_controllers;

/**
 * @author 13
 */

import com.groupX.ems.MainApp;
import com.groupX.ems.models.enums.Role;
import com.groupX.ems.utils.LocalStorageUtil;
import com.groupX.ems.view_models.EventViewModel;
import com.groupX.ems.view_models.PresenterViewModel;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;

public class RootViewController {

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
        Role role = LocalStorageUtil.getCurrentRoleOrAnonymous();
        if (role == Role.EVENT_ADMIN || role == Role.SYSTEM_ADMIN) {
            showEventAdminDashboard();
        } else {
            showLandingView();
        }
    }

    public void showLandingView() {
        setContent(loadWithController("/views/landing_view.fxml", () -> new LandingViewController(this)));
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

    public void refreshNavbar() {
        if (navbarController != null) {
            navbarController.refreshUserState();
        }
    }

    private void setContent(Node node) {
        if (contentStack != null) {
            contentStack.getChildren().setAll(node);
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


