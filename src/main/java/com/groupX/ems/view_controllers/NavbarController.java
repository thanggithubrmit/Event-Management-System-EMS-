package com.groupX.ems.view_controllers;

/**
 * @author 13
 */

import com.groupX.ems.MainApp;
import javafx.fxml.FXML;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NavbarController {

    private static final Logger LOGGER = LoggerFactory.getLogger(NavbarController.class);
    private RootViewController rootViewController;

    public void setRootViewController(RootViewController rootViewController) {
        this.rootViewController = rootViewController;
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
    private void onLogoClicked() {
        if (rootViewController != null) {
            rootViewController.showLandingView();
        } else {
            MainApp.switchScene("/views/root.fxml");
        }
    }
}


