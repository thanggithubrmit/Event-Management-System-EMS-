package com.groupX.ems.view_controllers;

/**
 * @author 13
 */

import com.groupX.ems.MainApp;
import com.groupX.ems.controllers.PresenterControllerAPI;
import com.groupX.ems.models.Event;
import com.groupX.ems.models.Session;
import com.groupX.ems.view_models.EventViewModel;
import com.groupX.ems.view_models.PresenterViewModel;
import com.groupX.ems.view_models.SessionViewModel;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;

import java.util.List;

public class PresenterProfileViewController {

    @FXML
    private ImageView photoImageView;
    @FXML
    private Label nameLabel;
    @FXML
    private Label titleOrgLabel;
    @FXML
    private Label aboutLabel;
    @FXML
    private ListView<SessionViewModel> upcomingSessionsListView;
    @FXML
    private FlowPane pastEventsPane;

    private final RootViewController root;
    private final PresenterControllerAPI presenterControllerAPI;
    private PresenterViewModel presenter;

    public PresenterProfileViewController(RootViewController root) {
        this.root = root;
        this.presenterControllerAPI = MainApp.getAppConfig().getPresenterControllerAPI();
    }

    @FXML
    public void initialize() {
        loadPresenterImage();
        if (presenter != null) {
            refresh();
        }
    }

    public void setPresenter(PresenterViewModel presenter) {
        this.presenter = presenter;
    }

    private void refresh() {
        if (presenter == null) return;
        nameLabel.setText(safe(presenter.getName()));
        String titleOrg = safe(presenter.getTitle());
        if (!safe(presenter.getOrganization()).isBlank()) {
            titleOrg = titleOrg + " • " + presenter.getOrganization();
        }
        titleOrgLabel.setText(titleOrg);
        aboutLabel.setText(safe(presenter.getBio()));

        loadUpcomingSessions();
        loadPastEvents();
    }

    private void loadUpcomingSessions() {
        List<Session> sessions = presenterControllerAPI.getUpcomingSessions(presenter.getId());
        List<SessionViewModel> vms = sessions.stream()
                .map(s -> new SessionViewModel(s.getId(), s.getTitle(), s.getVenue(), s.getStartTime(), s.getEndTime()))
                .toList();
        upcomingSessionsListView.getItems().setAll(vms);
    }

    private void loadPastEvents() {
        pastEventsPane.getChildren().clear();
        List<Event> events = presenterControllerAPI.getPastEventsLimited(presenter.getId(), 5);
        for (Event e : events) {
            try {
                FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("/views/components/event_card.fxml"));
                Node card = loader.load();
                EventCardController c = loader.getController();
                EventViewModel evm = EventViewModel.fromEvent(e);
                c.setEvent(evm);
                c.setOnViewDetails(root::showEventDetail);
                pastEventsPane.getChildren().add(card);
            } catch (Exception ignored) {
            }
        }
    }

    private String safe(String v) {
        return v == null ? "" : v;
    }

    private void loadPresenterImage() {
        if (photoImageView == null) return;
        
        // Try presenter.webp first, then fallback to default-presenter.png
        String[] imagePaths = {
            "/images/presenter.webp",
            "images/presenter.webp",
            "/images/default-presenter.png",
            "images/default-presenter.png"
        };
        
        for (String path : imagePaths) {
            try (var is = getClass().getResourceAsStream(path)) {
                if (is != null) {
                    Image img = new Image(is);
                    if (!img.isError()) {
                        photoImageView.setImage(img);
                        return;
                    }
                }
            } catch (Exception e) {
                // Try next path
            }
        }
        
        // Final fallback using ClassLoader
        try (var is = Thread.currentThread().getContextClassLoader().getResourceAsStream("images/presenter.webp")) {
            if (is != null) {
                Image img = new Image(is);
                if (!img.isError()) {
                    photoImageView.setImage(img);
                    return;
                }
            }
        } catch (Exception e) {
            // Ignore
        }
        
        // Last resort: default-presenter.png via ClassLoader
        try (var is = Thread.currentThread().getContextClassLoader().getResourceAsStream("images/default-presenter.png")) {
            if (is != null) {
                photoImageView.setImage(new Image(is));
            }
        } catch (Exception e) {
            // Ignore
        }
    }
}


