package com.groupX.ems.view_controllers;

/**
 * @author 13
 */

import com.groupX.ems.MainApp;
import com.groupX.ems.controllers.EventControllerAPI;
import com.groupX.ems.controllers.PresenterControllerAPI;
import com.groupX.ems.models.enums.EventType;
import com.groupX.ems.models.filters.EventFilter;
import com.groupX.ems.view_models.EventViewModel;
import com.groupX.ems.view_models.PresenterViewModel;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class LandingViewController {

    private static final Logger LOGGER = LoggerFactory.getLogger(LandingViewController.class);

    @FXML
    private TextField searchTextField;
    @FXML
    private ComboBox<EventType> eventTypeComboBox;
    @FXML
    private ComboBox<String> dateRangeComboBox;
    @FXML
    private ComboBox<String> locationComboBox;
    @FXML
    private ComboBox<String> availabilityComboBox;
    @FXML
    private ListView<EventViewModel> eventsListView;
    @FXML
    private FlowPane spotlightPresenterPane;
    @FXML
    private Label resultsCountLabel;
    @FXML
    private ComboBox<String> sortComboBox;

    private final RootViewController root;
    private final EventControllerAPI eventControllerAPI;
    private final PresenterControllerAPI presenterControllerAPI;

    public LandingViewController(RootViewController root) {
        this.root = root;
        this.eventControllerAPI = MainApp.getAppConfig().getEventControllerAPI();
        this.presenterControllerAPI = MainApp.getAppConfig().getPresenterControllerAPI();
    }

    @FXML
    public void initialize() {
        initFilters();
        initListView();
        loadInitial();
    }

    private void initFilters() {
        eventTypeComboBox.getItems().setAll(EventType.values());
        eventTypeComboBox.getSelectionModel().clearSelection();

        dateRangeComboBox.getItems().setAll("Any", "Today", "This Week", "This Month");
        dateRangeComboBox.getSelectionModel().selectFirst();

        locationComboBox.getItems().setAll("Any", "Hanoi", "HCMC", "Danang");
        locationComboBox.getSelectionModel().selectFirst();

        availabilityComboBox.getItems().setAll("All", "Available Only");
        availabilityComboBox.getSelectionModel().selectFirst();

        sortComboBox.getItems().setAll("Date", "Name");
        sortComboBox.getSelectionModel().selectFirst();
    }

    private void initListView() {
        eventsListView.setCellFactory(list -> new EventCardListCell(this::handleEventViewDetails));
    }

    private void loadInitial() {
        List<EventViewModel> events = eventControllerAPI.loadAllPublicEvents().stream()
                .map(EventViewModel::fromEvent)
                .toList();
        eventsListView.getItems().setAll(events);
        updateCount(events.size());

        loadFeaturedPresenters();
    }

    private void loadFeaturedPresenters() {
        spotlightPresenterPane.getChildren().clear();
        List<PresenterViewModel> presenters = presenterControllerAPI.getFeaturedPresenters(6).stream()
                .map(PresenterViewModel::fromPresenter)
                .toList();
        for (PresenterViewModel p : presenters) {
            try {
                FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("/views/components/presenter_card.fxml"));
                Node card = loader.load();
                PresenterCardController c = loader.getController();
                c.setPresenter(p);
                c.setOnViewProfile(root::showPresenterProfile);
                spotlightPresenterPane.getChildren().add(card);
            } catch (Exception e) {
                LOGGER.error("Failed to load presenter card", e);
            }
        }
    }

    @FXML
    private void onSearchClicked() {
        EventFilter filter = buildFilter();
        List<EventViewModel> events = eventControllerAPI.searchPublicEvents(filter).stream()
                .map(EventViewModel::fromEvent)
                .toList();
        eventsListView.getItems().setAll(events);
        updateCount(events.size());
    }

    @FXML
    private void onClearFiltersClicked() {
        searchTextField.clear();
        eventTypeComboBox.getSelectionModel().clearSelection();
        dateRangeComboBox.getSelectionModel().selectFirst();
        locationComboBox.getSelectionModel().selectFirst();
        availabilityComboBox.getSelectionModel().selectFirst();
        loadInitial();
    }

    private EventFilter buildFilter() {
        String search = searchTextField != null ? searchTextField.getText() : null;
        String location = locationComboBox != null ? locationComboBox.getSelectionModel().getSelectedItem() : null;
        if ("Any".equalsIgnoreCase(location)) {
            location = null;
        }
        boolean onlyAvailable = "Available Only".equalsIgnoreCase(
                availabilityComboBox != null ? availabilityComboBox.getSelectionModel().getSelectedItem() : "");

        EventType type = eventTypeComboBox != null ? eventTypeComboBox.getSelectionModel().getSelectedItem() : null;
        String eventType = type != null ? type.name() : null;

        // Date range options are stubbed for now; we leave start/end null.
        return new EventFilter(eventType, null, null, location, onlyAvailable, search);
    }

    private void handleEventViewDetails(EventViewModel event) {
        root.showEventDetail(event);
    }

    private void updateCount(int count) {
        if (resultsCountLabel != null) {
            resultsCountLabel.setText("Showing " + count + " events");
        }
    }

    private static class EventCardListCell extends ListCell<EventViewModel> {
        private final java.util.function.Consumer<EventViewModel> onViewDetails;
        private Node graphic;
        private EventCardController controller;

        private EventCardListCell(java.util.function.Consumer<EventViewModel> onViewDetails) {
            this.onViewDetails = onViewDetails;
        }

        @Override
        protected void updateItem(EventViewModel item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            try {
                if (graphic == null) {
                    FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("/views/components/event_card.fxml"));
                    graphic = loader.load();
                    controller = loader.getController();
                }
                controller.setEvent(item);
                controller.setOnViewDetails(onViewDetails);
                setText(null);
                setGraphic(graphic);
            } catch (Exception e) {
                setText(item.getName());
                setGraphic(null);
            }
        }
    }
}


