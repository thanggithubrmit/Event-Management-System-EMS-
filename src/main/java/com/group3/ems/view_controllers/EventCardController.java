package com.group3.ems.view_controllers;

/**
 * @author group3
 */

import com.group3.ems.MainApp;
import com.group3.ems.view_models.EventViewModel;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.util.function.Consumer;

public class EventCardController {

    private static final Logger LOGGER = LoggerFactory.getLogger(EventCardController.class);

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
            loadEventImage(event.getId());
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

    private void loadEventImage(long eventId) {
        Task<Image> imageTask = new Task<Image>() {
            @Override
            protected Image call() {
                try {
                    // Try to load from DB
                    byte[] imageData = MainApp.getAppConfig().getEventControllerAPI().getEventImageOrDefault(eventId);
                    
                    if (imageData != null && imageData.length > 0) {
                        try {
                            Image img = new Image(new ByteArrayInputStream(imageData));
                            // Check if image loaded successfully
                            if (!img.isError()) {
                                return img;
                            }
                        } catch (Exception ex) {
                            LOGGER.warn("Failed to create Image from event image data for event {}", eventId, ex);
                        }
                    }
                    
                    // Fallback to default - try multiple paths
                    return loadDefaultImageResource();
                } catch (Exception e) {
                    LOGGER.warn("Failed to load event image for event {}", eventId, e);
                    return loadDefaultImageResource();
                }
            }
            
            private Image loadDefaultImageResource() {
                String[] paths = {
                    "/images/default-event.png",
                    "images/default-event.png"
                };
                
                // Try getClass().getResourceAsStream first
                for (String path : paths) {
                    try (var is = getClass().getResourceAsStream(path)) {
                        if (is != null) {
                            Image img = new Image(is);
                            if (!img.isError()) {
                                return img;
                            }
                        }
                    } catch (Exception e) {
                        LOGGER.debug("Failed to load default image from {}", path, e);
                    }
                }
                
                // Try ClassLoader as fallback
                try (var is = Thread.currentThread().getContextClassLoader().getResourceAsStream("images/default-event.png")) {
                    if (is != null) {
                        Image img = new Image(is);
                        if (!img.isError()) {
                            return img;
                        }
                    }
                } catch (Exception e) {
                    LOGGER.warn("Failed to load default image using ClassLoader", e);
                }
                
                return null;
            }
        };
        
        imageTask.setOnSucceeded(e -> {
            Image img = imageTask.getValue();
            Platform.runLater(() -> {
                if (img != null && !img.isError()) {
                    eventImageView.setImage(img);
                } else {
                    // Final fallback - try to load directly
                    loadDefaultImageDirectly();
                }
            });
        });
        
        imageTask.setOnFailed(e -> {
            LOGGER.error("Failed to load event image", imageTask.getException());
            Platform.runLater(this::loadDefaultImageDirectly);
        });
        
        new Thread(imageTask).start();
    }
    
    private void loadDefaultImageDirectly() {
        try {
            Image defaultImg = new Image(getClass().getResourceAsStream("/images/default-event.png"));
            if (!defaultImg.isError()) {
                eventImageView.setImage(defaultImg);
            } else {
                LOGGER.warn("Default image loaded but has error state");
            }
        } catch (Exception ex) {
            LOGGER.error("Failed to load default image in fallback", ex);
        }
    }
}


