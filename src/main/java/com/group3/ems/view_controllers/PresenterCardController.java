package com.group3.ems.view_controllers;

/**
 * @author group3
 */

import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.group3.ems.MainApp;
import com.group3.ems.view_models.PresenterViewModel;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

public class PresenterCardController {

    private static final Logger LOGGER = LoggerFactory.getLogger(PresenterCardController.class);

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

    @FXML
    public void initialize() {
    }

    public void setPresenter(PresenterViewModel presenter) {
        this.presenter = presenter;
        if (presenter == null) return;
        
        if (nameLabel != null) {
            nameLabel.setText(defaultString(presenter.getName()));
        }
        if (titleLabel != null) {
            String titleOrg = defaultString(presenter.getTitle());
            if (!defaultString(presenter.getOrganization()).isBlank()) {
                titleOrg = titleOrg + " • " + presenter.getOrganization();
            }
            titleLabel.setText(titleOrg);
        }
        if (bioLabel != null) {
            bioLabel.setText(defaultString(presenter.getBio()));
        }
        
        loadPresenterImage();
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

    private void loadPresenterImage() {
        if (photoImageView == null) {
            LOGGER.debug("photoImageView is null, cannot load presenter image");
            return;
        }
        

        Task<Image> imageTask = new Task<Image>() {
            @Override
            protected Image call() {
                String[] imagePaths = {
                    "/images/person.jpeg",
                    "/images/default-event.png",
                    "/images/default-user.png"
                };
                
                for (String path : imagePaths) {
                    try (var is = MainApp.class.getResourceAsStream(path)) {
                        if (is != null) {
                            Image img = new Image(is);
                            if (!img.isError()) {
                                LOGGER.debug("Successfully loaded presenter image from {}", path);
                                return img;
                            }
                        }
                    } catch (Exception e) {
                        LOGGER.debug("Failed to load image from {}: {}", path, e.getMessage());
                    }
                }
                
                String[] classLoaderPaths = {
                    "images/person.jpeg",
                    "images/default-event.png",
                    "images/default-user.png"
                };
                
                for (String path : classLoaderPaths) {
                    try (var is = Thread.currentThread().getContextClassLoader().getResourceAsStream(path)) {
                        if (is != null) {
                            Image img = new Image(is);
                            if (!img.isError()) {
                                LOGGER.debug("Successfully loaded presenter image from {} via ClassLoader", path);
                                return img;
                            }
                        }
                    } catch (Exception e) {
                        LOGGER.debug("Failed to load image from {} via ClassLoader: {}", path, e.getMessage());
                    }
                }
                
                LOGGER.warn("Failed to load any presenter image - all fallbacks exhausted");
                return null;
            }
        };
        
        imageTask.setOnSucceeded(e -> {
            Image img = imageTask.getValue();
            Platform.runLater(() -> {
                if (photoImageView != null) {
                    if (img != null && !img.isError()) {
                        photoImageView.setImage(img);
                        photoImageView.setVisible(true);
                        LOGGER.debug("Presenter image successfully set in ImageView");
                    } else {
                        LOGGER.warn("Presenter image failed to load - img is null or has error");
                        loadFallbackImageSync();
                    }
                } else {
                    LOGGER.warn("photoImageView is null when trying to set image");
                }
            });
        });
        
        imageTask.setOnFailed(e -> {
            LOGGER.error("Image loading task failed", imageTask.getException());
            Platform.runLater(() -> {
                try (var is = MainApp.class.getResourceAsStream("/images/default-user.png")) {
                    if (is != null && photoImageView != null) {
                        Image img = new Image(is);
                        if (!img.isError()) {
                            photoImageView.setImage(img);
                        }
                    }
                } catch (Exception ex) {
                    LOGGER.error("Final fallback image load failed", ex);
                }
            });
        });
        
        new Thread(imageTask).start();
    }
    
    private void loadFallbackImageSync() {
        if (photoImageView == null) return;
        
        String[] fallbackPaths = {
            "/images/person.jpeg",
            "/images/default-event.png"
        };
        
        for (String path : fallbackPaths) {
            try (var is = MainApp.class.getResourceAsStream(path)) {
                if (is != null) {
                    Image img = new Image(is);
                    if (!img.isError()) {
                        photoImageView.setImage(img);
                        photoImageView.setVisible(true);
                        LOGGER.debug("Fallback image loaded synchronously from {}", path);
                        return;
                    }
                }
            } catch (Exception ex) {
                LOGGER.debug("Failed to load fallback image from {}", path, ex);
            }
        }
    }
}


