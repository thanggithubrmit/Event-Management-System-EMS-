package com.groupX.ems.view_controllers;

/**
 * @author 13
 */

import com.groupX.ems.view_models.PresenterViewModel;
import javafx.fxml.FXML;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.util.function.Consumer;

public class PresenterCardController {

    @FXML
    private ImageView photoImageView;
    @FXML
    private Label nameLabel;
    @FXML
    private Label titleLabel;
    @FXML
    private Label bioLabel;
    @FXML
    private Hyperlink viewProfileButton;

    private PresenterViewModel presenter;
    private Consumer<PresenterViewModel> onViewProfile;

    public void setPresenter(PresenterViewModel presenter) {
        this.presenter = presenter;
        if (presenter == null) return;
        nameLabel.setText(defaultString(presenter.getName()));
        String titleOrg = defaultString(presenter.getTitle());
        if (!defaultString(presenter.getOrganization()).isBlank()) {
            titleOrg = titleOrg + " • " + presenter.getOrganization();
        }
        titleLabel.setText(titleOrg);
        bioLabel.setText(defaultString(presenter.getBio()));
        try {
            photoImageView.setImage(new Image(getClass().getResourceAsStream("/images/default-presenter.png")));
        } catch (Exception ignored) {
        }
    }

    public void setOnViewProfile(Consumer<PresenterViewModel> callback) {
        this.onViewProfile = callback;
    }

    @FXML
    private void handleViewProfile() {
        if (onViewProfile != null && presenter != null) {
            onViewProfile.accept(presenter);
        }
    }

    private String defaultString(String v) {
        return v == null ? "" : v;
    }
}


