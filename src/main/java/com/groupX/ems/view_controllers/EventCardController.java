package com.groupX.ems.view_controllers;

/**
 * @author 13
 */

import com.groupX.ems.view_models.EventViewModel;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.util.function.Consumer;

public class EventCardController {

    @FXML
    private ImageView eventImageView;
    @FXML
    private Label typeBadgeLabel;
    @FXML
    private Label titleLabel;
    @FXML
    private Label subtitleLabel;
    @FXML
    private Label dateLabel;
    @FXML
    private Label locationLabel;
    @FXML
    private Label capacityLabel;
    @FXML
    private ProgressBar capacityProgressBar;
    @FXML
    private Button viewDetailsButton;

    private EventViewModel event;
    private Consumer<EventViewModel> onViewDetails;

    public void setEvent(EventViewModel event) {
        this.event = event;
        if (event == null) return;

        titleLabel.setText(defaultString(event.getName()));
        subtitleLabel.setText(defaultString(event.getSubtitle()));
        dateLabel.setText(defaultString(event.getDateRange()));
        locationLabel.setText(defaultString(event.getLocation()));
        typeBadgeLabel.setText(defaultString(event.getEventType()).isBlank() ? defaultString(event.getType()) : defaultString(event.getEventType()));

        int registered = event.getRegisteredCount();
        int capacity = event.getCapacity();
        capacityLabel.setText(registered + " / " + capacity + " registered");
        capacityProgressBar.setProgress(capacity > 0 ? (double) registered / (double) capacity : 0.0);

        if (eventImageView != null) {
            try {
                eventImageView.setImage(new Image(getClass().getResourceAsStream("/images/default-event.png")));
            } catch (Exception ignored) {
            }
        }
    }

    public void setOnViewDetails(Consumer<EventViewModel> callback) {
        this.onViewDetails = callback;
    }

    @FXML
    private void handleViewDetails() {
        if (onViewDetails != null && event != null) {
            onViewDetails.accept(event);
        }
    }

    private String defaultString(String v) {
        return v == null ? "" : v;
    }
}


