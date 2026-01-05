package com.group3.ems.view_controllers;

/**
 * @author group3
 */

import com.group3.ems.MainApp;
import com.group3.ems.controllers.EventControllerAPI;
import com.group3.ems.controllers.PresenterControllerAPI;
import com.group3.ems.models.enums.EventType;
import com.group3.ems.models.filters.EventFilter;
import com.group3.ems.view_models.EventViewModel;
import com.group3.ems.view_models.PresenterViewModel;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.FlowPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class LandingViewController {

    private static final Logger LOGGER = LoggerFactory.getLogger(LandingViewController.class);

    @FXML
    private TextField searchTextField;
    @FXML
    private ComboBox<EventType> eventTypeComboBox;
    @FXML
    private DatePicker startDatePicker;
    @FXML
    private DatePicker endDatePicker;
    @FXML
    private ComboBox<String> locationComboBox;
    @FXML
    private ComboBox<String> availabilityComboBox;
    
    // Changed from ListView to FlowPane for Grid Layout
    @FXML
    private FlowPane eventsFlowPane; 
    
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
        setupAutoFilterListeners();
        // initListView(); // Removed as we are using FlowPane directly
        loadInitial();
    }

    private void initFilters() {
        eventTypeComboBox.getItems().setAll(EventType.values());
        eventTypeComboBox.getSelectionModel().clearSelection();

        // Date pickers - no default selection
        startDatePicker.setValue(null);
        endDatePicker.setValue(null);

        locationComboBox.getItems().setAll("Any", "Hanoi", "HCMC", "Danang");
        locationComboBox.getSelectionModel().selectFirst();

        availabilityComboBox.getItems().setAll("All", "Available Only");
        availabilityComboBox.getSelectionModel().selectFirst();

        sortComboBox.getItems().setAll("Date", "Name");
        sortComboBox.getSelectionModel().selectFirst();
    }

    private void setupAutoFilterListeners() {
        // Auto-filter when event type changes
        eventTypeComboBox.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            applyFilters();
        });

        // Auto-filter when date pickers change
        startDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> {
            // Validate: end date should not be before start date
            if (newVal != null && endDatePicker.getValue() != null && newVal.isAfter(endDatePicker.getValue())) {
                endDatePicker.setValue(newVal);
            }
            applyFilters();
        });

        endDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> {
            // Validate: start date should not be after end date
            if (newVal != null && startDatePicker.getValue() != null && newVal.isBefore(startDatePicker.getValue())) {
                startDatePicker.setValue(newVal);
            }
            applyFilters();
        });

        // Auto-filter when location changes
        locationComboBox.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            applyFilters();
        });

        // Auto-filter when availability changes
        availabilityComboBox.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            applyFilters();
        });

        // Auto-sort when sort selection changes
        sortComboBox.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            applyFilters();
        });

        // Auto-filter on Enter key in search field
        searchTextField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                applyFilters();
            }
        });

        // Optional: Auto-filter as user types (debounced - can be added later if needed)
        // For now, filter on Enter key press
    }

    private void loadInitial() {
        List<EventViewModel> events = eventControllerAPI.loadAllPublicEvents().stream()
                .map(EventViewModel::fromEvent)
                .collect(Collectors.toList());
        
        // Apply sorting
        events = applySorting(events);
        
        displayEventsInGrid(events);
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
        applyFilters();
    }

    private void applyFilters() {
        EventFilter filter = buildFilter();
        List<EventViewModel> events = eventControllerAPI.searchPublicEvents(filter).stream()
                .map(EventViewModel::fromEvent)
                .collect(Collectors.toList());
        
        // Apply sorting
        events = applySorting(events);
        
        displayEventsInGrid(events);
    }

    @FXML
    private void onClearFiltersClicked() {
        searchTextField.clear();
        eventTypeComboBox.getSelectionModel().clearSelection();
        startDatePicker.setValue(null);
        endDatePicker.setValue(null);
        locationComboBox.getSelectionModel().selectFirst();
        availabilityComboBox.getSelectionModel().selectFirst();
        loadInitial();
    }

    // New helper method to populate the grid
    private void displayEventsInGrid(List<EventViewModel> events) {
        if (eventsFlowPane == null) return;
        
        eventsFlowPane.getChildren().clear();
        
        for (EventViewModel event : events) {
            try {
                FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("/views/components/event_card.fxml"));
                Node card = loader.load();
                
                // Configure the controller
                EventCardController c = loader.getController();
                c.setEvent(event);
                c.setOnViewDetails(this::handleEventViewDetails);
                
                // Add to FlowPane
                eventsFlowPane.getChildren().add(card);
            } catch (Exception e) {
                LOGGER.error("Failed to load event card for grid", e);
            }
        }
        
        updateCount(events.size());
    }

    private EventFilter buildFilter() {
        String search = searchTextField != null ? searchTextField.getText() : null;
        if (search != null && search.trim().isEmpty()) {
            search = null;
        }
        
        String location = locationComboBox != null ? locationComboBox.getSelectionModel().getSelectedItem() : null;
        if ("Any".equalsIgnoreCase(location)) {
            location = null;
        }
        
        boolean onlyAvailable = "Available Only".equalsIgnoreCase(
                availabilityComboBox != null ? availabilityComboBox.getSelectionModel().getSelectedItem() : "");

        EventType type = eventTypeComboBox != null ? eventTypeComboBox.getSelectionModel().getSelectedItem() : null;
        String eventType = type != null ? type.name() : null;

        LocalDate startDate = startDatePicker != null ? startDatePicker.getValue() : null;
        LocalDate endDate = endDatePicker != null ? endDatePicker.getValue() : null;

        return new EventFilter(eventType, startDate, endDate, location, onlyAvailable, search);
    }

    private void handleEventViewDetails(EventViewModel event) {
        root.showEventDetail(event);
    }

    private void updateCount(int count) {
        if (resultsCountLabel != null) {
            resultsCountLabel.setText("Showing " + count + " events");
        }
    }

    private List<EventViewModel> applySorting(List<EventViewModel> events) {
        if (events == null || events.isEmpty()) {
            return events;
        }

        String sortBy = sortComboBox != null && sortComboBox.getSelectionModel().getSelectedItem() != null
                ? sortComboBox.getSelectionModel().getSelectedItem()
                : "Date";

        if ("Name".equalsIgnoreCase(sortBy)) {
            // Sort by name (A-Z)
            return events.stream()
                    .sorted(Comparator.comparing(event -> {
                        String name = event.getName();
                        return name != null ? name.toLowerCase() : "";
                    }))
                    .collect(Collectors.toList());
        } else {
            // Sort by date (earliest first)
            return events.stream()
                    .sorted(Comparator.comparing(event -> {
                        try {
                            String dateStr = event.getStartDateText();
                            if (dateStr == null || dateStr.isEmpty()) {
                                return LocalDate.MAX; // Put events without dates at the end
                            }
                            return LocalDate.parse(dateStr);
                        } catch (DateTimeParseException e) {
                            LOGGER.debug("Failed to parse date for sorting: {}", event.getStartDateText());
                            return LocalDate.MAX; // Put invalid dates at the end
                        }
                    }))
                    .collect(Collectors.toList());
        }
    }
}