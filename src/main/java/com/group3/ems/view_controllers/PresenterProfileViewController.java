package com.group3.ems.view_controllers;

/**
 * @author group3
 */

import com.group3.ems.MainApp;
import com.group3.ems.controllers.PresenterControllerAPI;
import com.group3.ems.models.Event;
import com.group3.ems.models.Session;
import com.group3.ems.view_models.EventViewModel;
import com.group3.ems.view_models.PresenterViewModel;
import com.group3.ems.view_models.SessionViewModel;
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
        
        // JavaFX does NOT support WebP format - only BMP, GIF, JPEG, PNG
        // Use person.jpeg as primary (valid JPEG format), same as PersonProfileViewController
        String[] imagePaths = {
            "/images/person.jpeg",
            "images/person.jpeg",
            "/images/default-user.png",
            "images/default-user.png"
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
        try (var is = Thread.currentThread().getContextClassLoader().getResourceAsStream("images/person.jpeg")) {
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
        
        // Last resort: default-user.png via ClassLoader
        try (var is = Thread.currentThread().getContextClassLoader().getResourceAsStream("images/default-user.png")) {
            if (is != null) {
                photoImageView.setImage(new Image(is));
            }
        } catch (Exception e) {
            // Ignore
        }
    }
}


