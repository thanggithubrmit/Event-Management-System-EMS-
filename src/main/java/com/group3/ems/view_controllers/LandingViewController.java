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
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.FlowPane;
import javafx.util.Duration;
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
    @FXML
    private ProgressIndicator loadingIndicator;
    @FXML
    private Button prevPageButton;
    @FXML
    private Button nextPageButton;
    @FXML
    private Label pageInfoLabel;

    private final RootViewController root;
    private final EventControllerAPI eventControllerAPI;
    private final PresenterControllerAPI presenterControllerAPI;
    
    // Debounce timer for filter changes
    private PauseTransition debounceTimer;

    // Paging (avoid UI freeze by loading only a small page)
    private int currentPage = 0;
    private static final int PAGE_SIZE = 9;
    private boolean lastPageHadNext = false;

    public LandingViewController(RootViewController root) {
        this.root = root;
        this.eventControllerAPI = MainApp.getAppConfig().getEventControllerAPI();
        this.presenterControllerAPI = MainApp.getAppConfig().getPresenterControllerAPI();
    }

    @FXML
    public void initialize() {
        initFilters();
        setupAutoFilterListeners();
        initDebounceTimer();
        // initListView(); // Removed as we are using FlowPane directly
        loadInitial();
    }
    
    private void initDebounceTimer() {
        debounceTimer = new PauseTransition(Duration.millis(300));
        debounceTimer.setOnFinished(e -> applyFiltersAsync());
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
        // Auto-filter when event type changes (debounced)
        eventTypeComboBox.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            currentPage = 0;
            applyFiltersDebounced();
        });

        // Auto-filter when date pickers change (debounced)
        startDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> {
            // Validate: end date should not be before start date
            if (newVal != null && endDatePicker.getValue() != null && newVal.isAfter(endDatePicker.getValue())) {
                endDatePicker.setValue(newVal);
            }
            currentPage = 0;
            applyFiltersDebounced();
        });

        endDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> {
            // Validate: start date should not be after end date
            if (newVal != null && startDatePicker.getValue() != null && newVal.isBefore(startDatePicker.getValue())) {
                startDatePicker.setValue(newVal);
            }
            currentPage = 0;
            applyFiltersDebounced();
        });

        // Auto-filter when location changes (debounced)
        locationComboBox.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            currentPage = 0;
            applyFiltersDebounced();
        });

        // Auto-filter when availability changes (debounced)
        availabilityComboBox.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            currentPage = 0;
            applyFiltersDebounced();
        });

        // Auto-sort when sort selection changes (debounced)
        sortComboBox.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            currentPage = 0;
            applyFiltersDebounced();
        });

        // Auto-filter on Enter key in search field (immediate, no debounce)
        searchTextField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                currentPage = 0;
                applyFiltersAsync();
            }
        });
    }
    
    private void applyFiltersDebounced() {
        if (debounceTimer != null) {
            debounceTimer.playFromStart();
        }
    }

    private void loadInitial() {
        setLoading(true);
        
        // Load events asynchronously
        Task<List<EventViewModel>> loadEventsTask = new Task<List<EventViewModel>>() {
            @Override
            protected List<EventViewModel> call() {
                try {
                    LOGGER.debug("Loading all public events...");
                    currentPage = 0;
                    return eventControllerAPI.loadAllPublicEventsPaged(PAGE_SIZE, 0).stream()
                            .map(EventViewModel::fromEvent)
                            .collect(Collectors.toList());
                } catch (Exception e) {
                    LOGGER.error("Error loading events", e);
                    throw new RuntimeException("Failed to load events: " + e.getMessage(), e);
                }
            }
        };
        
        loadEventsTask.setOnSucceeded(e -> {
            try {
                List<EventViewModel> events = loadEventsTask.getValue();
                // Apply sorting on UI thread
                events = applySorting(events);
                displayEventsInGrid(events);
                updatePaginationState(events.size());
                // Load presenters after events are displayed
                loadFeaturedPresenters();
            } catch (Exception ex) {
                LOGGER.error("Error processing events", ex);
                showErrorAlert("Error", "Failed to display events: " + ex.getMessage());
                setLoading(false);
            }
        });
        
        loadEventsTask.setOnFailed(e -> {
            LOGGER.error("Task failed", loadEventsTask.getException());
            showErrorAlert("Error", "Failed to load events. Please try again.");
            setLoading(false);
        });
        
        new Thread(loadEventsTask).start();
    }

    private void loadFeaturedPresenters() {
        if (spotlightPresenterPane == null) return;
        
        // Load presenters asynchronously
        Task<List<PresenterViewModel>> loadPresentersTask = new Task<List<PresenterViewModel>>() {
            @Override
            protected List<PresenterViewModel> call() {
                try {
                    LOGGER.debug("Loading featured presenters...");
                    return presenterControllerAPI.getFeaturedPresenters(6).stream()
                            .map(PresenterViewModel::fromPresenter)
                            .toList();
                } catch (Exception e) {
                    LOGGER.error("Error loading presenters", e);
                    throw new RuntimeException("Failed to load presenters: " + e.getMessage(), e);
                }
            }
        };
        
        loadPresentersTask.setOnSucceeded(e -> {
            try {
                Platform.runLater(() -> spotlightPresenterPane.getChildren().clear());
                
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
                        Platform.runLater(() -> spotlightPresenterPane.getChildren().add(card));
                    } catch (Exception ex) {
                        LOGGER.error("Failed to load presenter card", ex);
                    }
                }
                
                setLoading(false);
            } catch (Exception ex) {
                LOGGER.error("Error processing presenters", ex);
                setLoading(false);
            }
        });
        
        loadPresentersTask.setOnFailed(e -> {
            LOGGER.error("Task failed", loadPresentersTask.getException());
            setLoading(false);
        });
        
        new Thread(loadPresentersTask).start();
    }

    @FXML
    private void onSearchClicked() {
        applyFiltersAsync();
    }

    private void applyFiltersAsync() {
        setLoading(true);
        
        EventFilter filter = buildFilter();
        int offset = Math.max(0, currentPage) * PAGE_SIZE;
        
        // Search events asynchronously
        Task<List<EventViewModel>> searchTask = new Task<List<EventViewModel>>() {
            @Override
            protected List<EventViewModel> call() {
                try {
                    LOGGER.debug("Searching public events with filter: {}", filter);
                    return eventControllerAPI.searchPublicEventsPaged(filter, PAGE_SIZE, offset).stream()
                            .map(EventViewModel::fromEvent)
                            .collect(Collectors.toList());
                } catch (Exception e) {
                    LOGGER.error("Error searching events", e);
                    throw new RuntimeException("Failed to search events: " + e.getMessage(), e);
                }
            }
        };
        
        searchTask.setOnSucceeded(e -> {
            try {
                List<EventViewModel> events = searchTask.getValue();
                // Apply sorting on UI thread
                events = applySorting(events);
                displayEventsInGrid(events);
                updatePaginationState(events.size());
                setLoading(false);
            } catch (Exception ex) {
                LOGGER.error("Error processing search results", ex);
                showErrorAlert("Error", "Failed to display search results: " + ex.getMessage());
                setLoading(false);
            }
        });
        
        searchTask.setOnFailed(e -> {
            LOGGER.error("Search task failed", searchTask.getException());
            showErrorAlert("Error", "Failed to search events. Please try again.");
            setLoading(false);
        });
        
        new Thread(searchTask).start();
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
            Platform.runLater(() -> {
                resultsCountLabel.setText("Showing " + count + " events");
            });
        }
    }

    private void updatePaginationState(int fetchedCount) {
        lastPageHadNext = fetchedCount >= PAGE_SIZE;
        Platform.runLater(() -> {
            if (pageInfoLabel != null) {
                pageInfoLabel.setText("Page " + (currentPage + 1));
            }
            if (prevPageButton != null) {
                prevPageButton.setDisable(currentPage <= 0);
            }
            if (nextPageButton != null) {
                nextPageButton.setDisable(!lastPageHadNext);
            }
        });
    }

    @FXML
    private void onPrevPageClicked() {
        if (currentPage <= 0) return;
        currentPage--;
        applyFiltersAsync();
    }

    @FXML
    private void onNextPageClicked() {
        if (!lastPageHadNext) return;
        currentPage++;
        applyFiltersAsync();
    }
    
    private void setLoading(boolean loading) {
        Platform.runLater(() -> {
            if (loadingIndicator != null) {
                loadingIndicator.setVisible(loading);
                loadingIndicator.setManaged(loading);
            }
            
            // Disable filter controls during loading
            boolean disable = loading;
            if (eventTypeComboBox != null) eventTypeComboBox.setDisable(disable);
            if (startDatePicker != null) startDatePicker.setDisable(disable);
            if (endDatePicker != null) endDatePicker.setDisable(disable);
            if (locationComboBox != null) locationComboBox.setDisable(disable);
            if (availabilityComboBox != null) availabilityComboBox.setDisable(disable);
            if (sortComboBox != null) sortComboBox.setDisable(disable);
            if (searchTextField != null) searchTextField.setDisable(disable);
            
            // Update results label
            if (loading && resultsCountLabel != null) {
                resultsCountLabel.setText("Loading...");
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