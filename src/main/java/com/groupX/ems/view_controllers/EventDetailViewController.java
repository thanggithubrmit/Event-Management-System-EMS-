package com.groupX.ems.view_controllers;

/**
 * @author 13
 */

import com.groupX.ems.MainApp;
import com.groupX.ems.controllers.EventControllerAPI;
import com.groupX.ems.controllers.PresenterControllerAPI;
import com.groupX.ems.models.Session;
import com.groupX.ems.models.enums.Role;
import com.groupX.ems.utils.LocalStorageUtil;
import com.groupX.ems.view_models.EventViewModel;
import com.groupX.ems.view_models.PresenterViewModel;
import com.groupX.ems.view_models.SessionViewModel;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TabPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;

import java.util.List;

public class EventDetailViewController {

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
        try {
            if (heroImageView != null) {
                heroImageView.setImage(new Image(getClass().getResourceAsStream("/images/default-event.png")));
            }
        } catch (Exception ignored) {
        }
        
        // Update button state based on login status
        updateRegisterButtonState();
        
        if (event != null) {
            refresh();
        }
    }

    public void setEvent(EventViewModel event) {
        this.event = event;
    }

    private void refresh() {
        if (event == null) return;

        breadcrumbLabel.setText("Events > " + safe(event.getName()));
        eventTitleLabel.setText(safe(event.getName()));
        typeBadgeLabel.setText(!safe(event.getEventType()).isBlank() ? safe(event.getEventType()) : safe(event.getType()));
        dateInfoLabel.setText("📅 " + safe(event.getDateRange()));
        locationInfoLabel.setText("📍 " + safe(event.getLocation()));
        capacityInfoLabel.setText("👥 " + event.getRegisteredCount() + " / " + event.getCapacity());
        descriptionLabel.setText(safe(event.getSubtitle()));

        double ratio = event.getCapacity() > 0 ? (double) event.getRegisteredCount() / (double) event.getCapacity() : 0.0;
        capacityProgressBar.setProgress(ratio);
        capacityStatusLabel.setText(event.getCapacity() > 0 && event.getRegisteredCount() >= event.getCapacity() ? "Full" : "Available");

        loadSessions();
        loadPresenters();
        venueLabel.setText("Venue details will appear here.");
    }

    private void loadSessions() {
        List<Session> sessions = eventControllerAPI.getSessionsForEvent(event.getId());
        List<SessionViewModel> vms = sessions.stream()
                .map(s -> new SessionViewModel(s.getId(), s.getTitle(), s.getVenue(), s.getStartTime(), s.getEndTime()))
                .toList();
        sessionsListView.getItems().setAll(vms);
    }

    private void loadPresenters() {
        presentersPane.getChildren().clear();
        List<PresenterViewModel> presenters = eventControllerAPI.getPresentersForEvent(event.getId()).stream()
                .map(PresenterViewModel::fromPresenter)
                .toList();
        for (PresenterViewModel p : presenters) {
            try {
                FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("/views/components/presenter_card.fxml"));
                Node card = loader.load();
                PresenterCardController c = loader.getController();
                c.setPresenter(p);
                c.setOnViewProfile(root::showPresenterProfile);
                presentersPane.getChildren().add(card);
            } catch (Exception ignored) {
            }
        }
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
}


