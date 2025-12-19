package com.groupX.ems.view_controllers;

/**
 * @author 13
 */

import com.groupX.ems.MainApp;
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
    public void initialize() {
        // Wire navbar controller to this root controller
        wireNavbarController();
        showLandingView();
    }

    private void wireNavbarController() {
        try {
            // Find navbar in the scene and get its controller
            if (contentStack != null && contentStack.getScene() != null) {
                javafx.scene.Node navbar = contentStack.getScene().getRoot().lookup(".navbar");
                if (navbar != null) {
                    Object controller = navbar.getProperties().get("controller");
                    if (controller instanceof NavbarController navController) {
                        navController.setRootViewController(this);
                    }
                }
            }
        } catch (Exception e) {
            // If wiring fails, navigation will fallback to reloading scenes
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


