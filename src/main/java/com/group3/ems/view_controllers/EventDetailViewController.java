package com.group3.ems.view_controllers;

/**
 * @author group3
 */

import com.group3.ems.MainApp;
import com.group3.ems.controllers.EventControllerAPI;
import com.group3.ems.controllers.PresenterControllerAPI;
import com.group3.ems.models.Session;
import com.group3.ems.models.enums.Role;
import com.group3.ems.utils.LocalStorageUtil;
import com.group3.ems.view_models.EventViewModel;
import com.group3.ems.view_models.PresenterViewModel;
import com.group3.ems.view_models.SessionViewModel;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TabPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.scene.layout.FlowPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.util.List;

public class EventDetailViewController {

    private static final Logger LOGGER = LoggerFactory.getLogger(EventDetailViewController.class);

    @FXML
    private ImageView heroImageView;
    @FXML
    private Label breadcrumbLabel;
    @FXML
    private Label eventTitleLabel;
    @FXML
    private Label typeBadgeLabel;
    @FXML
    private Label dateInfoLabel;
    @FXML
    private Label locationInfoLabel;
    @FXML
    private Label capacityInfoLabel;
    @FXML
    private Label descriptionLabel;
    @FXML
    private Label capacityStatusLabel;
    @FXML
    private ProgressBar capacityProgressBar;
    @FXML
    private ListView<SessionViewModel> sessionsListView;
    @FXML
    private FlowPane presentersPane;
    @FXML
    private Label venueLabel;
    @FXML
    private TabPane tabPane;
    @FXML
    private Button registerEventButton;
    @FXML
    private ProgressIndicator sessionsLoadingIndicator;
    @FXML
    private ProgressIndicator presentersLoadingIndicator;

    private final RootViewController root;
    private final EventControllerAPI eventControllerAPI;
    private final PresenterControllerAPI presenterControllerAPI;

    private EventViewModel event;

    public EventDetailViewController(RootViewController root) {
        this.root = root;
        this.eventControllerAPI = MainApp.getAppConfig().getEventControllerAPI();
        this.presenterControllerAPI = MainApp.getAppConfig().getPresenterControllerAPI();
    }

    @FXML
    public void initialize() {
        // Update button state based on login status
        updateRegisterButtonState();
        
        if (event != null) {
            refresh();
        }
    }

    public void setEvent(EventViewModel event) {
        this.event = event;
        if (event != null) {
            refresh();
        }
    }

    private void refresh() {
        if (event == null) return;
        
        // Ensure FXML fields are initialized before accessing them
        if (breadcrumbLabel == null) {
            // FXML not yet loaded, will be called again from initialize()
            return;
        }

        breadcrumbLabel.setText("Events > " + safe(event.getName()));
        if (eventTitleLabel != null) {
            eventTitleLabel.setText(safe(event.getName()));
        }
        if (typeBadgeLabel != null) {
            typeBadgeLabel.setText(!safe(event.getEventType()).isBlank() ? safe(event.getEventType()) : safe(event.getType()));
        }
        if (dateInfoLabel != null) {
            dateInfoLabel.setText("📅 " + safe(event.getDateRange()));
        }
        if (locationInfoLabel != null) {
            locationInfoLabel.setText("📍 " + safe(event.getLocation()));
        }
        if (capacityInfoLabel != null) {
            capacityInfoLabel.setText("👥 " + event.getRegisteredCount() + " / " + event.getCapacity());
        }
        if (descriptionLabel != null) {
            descriptionLabel.setText(safe(event.getSubtitle()));
        }

        if (capacityProgressBar != null) {
            double ratio = event.getCapacity() > 0 ? (double) event.getRegisteredCount() / (double) event.getCapacity() : 0.0;
            capacityProgressBar.setProgress(ratio);
        }
        if (capacityStatusLabel != null) {
            capacityStatusLabel.setText(event.getCapacity() > 0 && event.getRegisteredCount() >= event.getCapacity() ? "Full" : "Available");
        }

        if (heroImageView != null) {
            loadHeroImage(event.getId());
        }
        
        if (sessionsListView != null) {
            loadSessions();
        }
        if (presentersPane != null) {
            loadPresenters();
        }
        if (venueLabel != null) {
            venueLabel.setText("Venue details will appear here.");
        }
    }

    private void loadSessions() {
        if (sessionsListView == null || event == null) return;
        
        setSessionsLoading(true);
        
        Task<List<SessionViewModel>> loadSessionsTask = new Task<List<SessionViewModel>>() {
            @Override
            protected List<SessionViewModel> call() {
                try {
                    LOGGER.debug("Loading sessions for event {}", event.getId());
                    List<Session> sessions = eventControllerAPI.getSessionsForEvent(event.getId());
                    return sessions.stream()
                            .map(s -> new SessionViewModel(s.getId(), s.getTitle(), s.getVenue(), s.getStartTime(), s.getEndTime()))
                            .toList();
                } catch (Exception e) {
                    LOGGER.error("Failed to load sessions", e);
                    throw new RuntimeException("Failed to load sessions: " + e.getMessage(), e);
                }
            }
        };
        
        loadSessionsTask.setOnSucceeded(e -> {
            try {
                List<SessionViewModel> vms = loadSessionsTask.getValue();
                Platform.runLater(() -> {
                    sessionsListView.getItems().setAll(vms);
                    setSessionsLoading(false);
                });
            } catch (Exception ex) {
                LOGGER.error("Error processing sessions", ex);
                Platform.runLater(() -> {
                    showErrorAlert("Error", "Failed to display sessions: " + ex.getMessage());
                    setSessionsLoading(false);
                });
            }
        });
        
        loadSessionsTask.setOnFailed(e -> {
            LOGGER.error("Load sessions task failed", loadSessionsTask.getException());
            Platform.runLater(() -> {
                showErrorAlert("Error", "Failed to load sessions. Please try again.");
                setSessionsLoading(false);
            });
        });
        
        new Thread(loadSessionsTask).start();
    }

    private void loadPresenters() {
        if (presentersPane == null || event == null) return;
        
        setPresentersLoading(true);
        Platform.runLater(() -> presentersPane.getChildren().clear());
        
        Task<List<PresenterViewModel>> loadPresentersTask = new Task<List<PresenterViewModel>>() {
            @Override
            protected List<PresenterViewModel> call() {
                try {
                    LOGGER.debug("Loading presenters for event {}", event.getId());
                    return eventControllerAPI.getPresentersForEvent(event.getId()).stream()
                            .map(PresenterViewModel::fromPresenter)
                            .toList();
                } catch (Exception e) {
                    LOGGER.error("Failed to load presenters", e);
                    throw new RuntimeException("Failed to load presenters: " + e.getMessage(), e);
                }
            }
        };
        
        loadPresentersTask.setOnSucceeded(e -> {
            try {
                List<PresenterViewModel> presenters = loadPresentersTask.getValue();
                
                // Load cards asynchronously
                for (PresenterViewModel p : presenters) {
                    try {
                        FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("/views/components/presenter_card.fxml"));
                        Node card = loader.load();
                        PresenterCardController c = loader.getController();
                        c.setPresenter(p);
                        c.setOnViewProfile(root::showPresenterProfile);
                        
                        // Add to pane on UI thread
                        Platform.runLater(() -> presentersPane.getChildren().add(card));
                    } catch (Exception ex) {
                        LOGGER.warn("Failed to load presenter card", ex);
                    }
                }
                
                Platform.runLater(() -> setPresentersLoading(false));
            } catch (Exception ex) {
                LOGGER.error("Error processing presenters", ex);
                Platform.runLater(() -> {
                    showErrorAlert("Error", "Failed to display presenters: " + ex.getMessage());
                    setPresentersLoading(false);
                });
            }
        });
        
        loadPresentersTask.setOnFailed(e -> {
            LOGGER.error("Load presenters task failed", loadPresentersTask.getException());
            Platform.runLater(() -> {
                showErrorAlert("Error", "Failed to load presenters. Please try again.");
                setPresentersLoading(false);
            });
        });
        
        new Thread(loadPresentersTask).start();
    }
    
    private void setSessionsLoading(boolean loading) {
        Platform.runLater(() -> {
            if (sessionsLoadingIndicator != null) {
                sessionsLoadingIndicator.setVisible(loading);
                sessionsLoadingIndicator.setManaged(loading);
            }
        });
    }
    
    private void setPresentersLoading(boolean loading) {
        Platform.runLater(() -> {
            if (presentersLoadingIndicator != null) {
                presentersLoadingIndicator.setVisible(loading);
                presentersLoadingIndicator.setManaged(loading);
            }
        });
    }
    
    private void showErrorAlert(String title, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }

    private String safe(String v) {
        return v == null ? "" : v;
    }

    @FXML
    private void onRegisterEventButtonClicked() {
        var userOpt = LocalStorageUtil.loadCurrentUser();
        
        if (userOpt.isEmpty() || userOpt.get().role() == Role.VISITOR) {
            // Not logged in -> go to Login
            MainApp.switchScene("/views/login.fxml");
        } else if (userOpt.get().role() == Role.ATTENDEE) {
            // Logged in as Attendee -> go to Attendee dashboard
            MainApp.switchScene("/views/attendee-dashboard.fxml");
        } else {
            // Other roles (Presenter, Admin) -> show message or go to their dashboard
            MainApp.switchScene("/views/login.fxml");
        }
    }

    private void updateRegisterButtonState() {
        if (registerEventButton == null) return;
        
        var userOpt = LocalStorageUtil.loadCurrentUser();
        if (userOpt.isEmpty() || userOpt.get().role() == Role.VISITOR) {
            registerEventButton.setText("Register for Event (Login Required)");
            registerEventButton.setDisable(false);
        } else if (userOpt.get().role() == Role.ATTENDEE) {
            registerEventButton.setText("Go to My Dashboard");
            registerEventButton.setDisable(false);
        } else {
            registerEventButton.setText("Register for Event");
            registerEventButton.setDisable(true);
        }
    }

    private void loadHeroImage(long eventId) {
        Task<Image> imageTask = new Task<Image>() {
            @Override
            protected Image call() {
                try {
                    // Try to load from DB
                    byte[] imageData = eventControllerAPI.getEventImageOrDefault(eventId);
                    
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
                    LOGGER.warn("Failed to load hero image for event {}", eventId, e);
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
                    heroImageView.setImage(img);
                } else {
                    // Final fallback - try to load directly
                    loadDefaultImageDirectly();
                }
            });
        });
        
        imageTask.setOnFailed(e -> {
            LOGGER.error("Failed to load hero image", imageTask.getException());
            Platform.runLater(this::loadDefaultImageDirectly);
        });
        
        new Thread(imageTask).start();
    }
    
    private void loadDefaultImageDirectly() {
        try {
            Image defaultImg = new Image(getClass().getResourceAsStream("/images/default-event.png"));
            if (!defaultImg.isError()) {
                heroImageView.setImage(defaultImg);
            } else {
                LOGGER.warn("Default image loaded but has error state");
            }
        } catch (Exception ex) {
            LOGGER.error("Failed to load default image in fallback", ex);
        }
    }
}


