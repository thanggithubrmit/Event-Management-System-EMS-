package com.group3.ems.view_controllers;

/**
 * @author group3
 */

import com.group3.ems.controllers.EventAdminController;
import com.group3.ems.models.enums.EventStatus;
import com.group3.ems.models.enums.EventType;
import com.group3.ems.models.enums.Role;
import com.group3.ems.models.enums.SessionStatus;
import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.utils.LocalStorageUtil;
import com.group3.ems.view_controllers.tabs.EventsTabHelper;
import com.group3.ems.view_controllers.tabs.OverviewTabHelper;
import com.group3.ems.view_controllers.tabs.SessionsTabHelper;
import com.group3.ems.view_controllers.tabs.TicketsTabHelper;
import com.group3.ems.view_controllers.eventadmin.EventAdminReportsTabHelper;
import com.group3.ems.view_models.EventViewModel;
import com.group3.ems.view_models.SessionViewModel;
import com.group3.ems.view_models.TicketViewModel;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;

import java.util.List;

public class EventAdminDashboardController {

    @FXML
    private Label currentRoleLabel;

    // Overview
    @FXML private Label totalEventsLabel;
    @FXML private Label activeSessionsLabel;
    @FXML private Label totalRegistrationsLabel;
    @FXML private Label upcomingEventsLabel;

    // Overview event list
    @FXML private ComboBox<EventType> overviewEventTypeFilterComboBox;
    @FXML private ComboBox<EventStatus> overviewEventStatusFilterComboBox;
    @FXML private TextField overviewEventSearchField;
    @FXML private TableView<com.group3.ems.repositories.EventRepository.EventAdminOverviewRow> overviewEventsTableView;
    @FXML private TableColumn<com.group3.ems.repositories.EventRepository.EventAdminOverviewRow, String> overviewEventIdCol;
    @FXML private TableColumn<com.group3.ems.repositories.EventRepository.EventAdminOverviewRow, String> overviewEventNameCol;
    @FXML private TableColumn<com.group3.ems.repositories.EventRepository.EventAdminOverviewRow, String> overviewEventTypeCol;
    @FXML private TableColumn<com.group3.ems.repositories.EventRepository.EventAdminOverviewRow, String> overviewEventStatusCol;
    @FXML private TableColumn<com.group3.ems.repositories.EventRepository.EventAdminOverviewRow, String> overviewEventStartCol;
    @FXML private TableColumn<com.group3.ems.repositories.EventRepository.EventAdminOverviewRow, String> overviewEventEndCol;
    @FXML private TableColumn<com.group3.ems.repositories.EventRepository.EventAdminOverviewRow, String> overviewEventLocationCol;
    @FXML private TableColumn<com.group3.ems.repositories.EventRepository.EventAdminOverviewRow, String> overviewSessionCountCol;
    @FXML private TableColumn<com.group3.ems.repositories.EventRepository.EventAdminOverviewRow, String> overviewRegistrationCountCol;
    @FXML private TableColumn<com.group3.ems.repositories.EventRepository.EventAdminOverviewRow, String> overviewActiveTicketCountCol;
    @FXML private TableColumn<com.group3.ems.repositories.EventRepository.EventAdminOverviewRow, String> overviewUsedTicketCountCol;
    @FXML private TableColumn<com.group3.ems.repositories.EventRepository.EventAdminOverviewRow, String> overviewCancelledTicketCountCol;
    @FXML private TableColumn<com.group3.ems.repositories.EventRepository.EventAdminOverviewRow, String> overviewPresenterCountCol;
    @FXML private TableColumn<com.group3.ems.repositories.EventRepository.EventAdminOverviewRow, String> overviewTotalCapacityCol;
    @FXML private TableColumn<com.group3.ems.repositories.EventRepository.EventAdminOverviewRow, String> overviewOccupancyPercentCol;

    // Events tab
    @FXML private ComboBox<EventType> eventTypeFilterComboBox;
    @FXML private ComboBox<EventStatus> eventStatusFilterComboBox;
    @FXML private TextField eventSearchField;
    @FXML private TableView<EventViewModel> eventsTableView;
    @FXML private TableColumn<EventViewModel, String> eventNameCol;
    @FXML private TableColumn<EventViewModel, String> eventTypeCol;
    @FXML private TableColumn<EventViewModel, String> eventStartCol;
    @FXML private TableColumn<EventViewModel, String> eventEndCol;
    @FXML private TableColumn<EventViewModel, String> eventStatusCol;
    @FXML private TableColumn<EventViewModel, String> eventLocationCol;

    // Sessions tab
    @FXML private ComboBox<EventViewModel> eventForSessionsComboBox;
    @FXML private TextField sessionsSearchField;
    @FXML private ComboBox<SessionStatus> sessionStatusFilterComboBox;
    @FXML private TableView<SessionViewModel> sessionsTableView;
    @FXML private TableColumn<SessionViewModel, String> sessionTitleCol;
    @FXML private TableColumn<SessionViewModel, String> sessionDateTimeCol;
    @FXML private TableColumn<SessionViewModel, String> sessionPresentersCol;
    @FXML private TableColumn<SessionViewModel, String> sessionCapacityCol;
    @FXML private TableColumn<SessionViewModel, String> sessionRegisteredCol;
    @FXML private TableColumn<SessionViewModel, String> sessionAvailableCol;

    // Tickets tab
    @FXML private ComboBox<EventViewModel> eventFilterForTicketsComboBox;
    @FXML private ComboBox<SessionViewModel> sessionFilterForTicketsComboBox;
    @FXML private ComboBox<TicketStatus> ticketStatusFilterComboBox;
    @FXML private DatePicker ticketDateFromPicker;
    @FXML private DatePicker ticketDateToPicker;
    @FXML private TextField ticketSearchField;
    @FXML private TableView<TicketViewModel> ticketsTableView;
    @FXML private TableColumn<TicketViewModel, String> ticketIdCol;
    @FXML private TableColumn<TicketViewModel, String> ticketAttendeeCol;
    @FXML private TableColumn<TicketViewModel, String> ticketEventCol;
    @FXML private TableColumn<TicketViewModel, String> ticketSessionCol;
    @FXML private TableColumn<TicketViewModel, String> ticketStatusCol;
    @FXML private TableColumn<TicketViewModel, String> ticketRegistrationDateCol;

    // Reports tab (MVP charts)
    @FXML private DatePicker reportsFromDatePicker;
    @FXML private DatePicker reportsToDatePicker;
    @FXML private ComboBox<EventViewModel> reportsEventFilterComboBox;
    @FXML private Button reportsApplyButton;
    @FXML private Button reportsClearButton;
    @FXML private Button reportsRefreshButton;
    @FXML private Button reportsExportCsvButton;
    @FXML private ProgressIndicator reportsLoadingIndicator;
    @FXML private Label reportsTotalAttendanceValueLabel;
    @FXML private Label reportsAvgOccupancyValueLabel;
    @FXML private Label reportsTotalTicketsValueLabel;
    @FXML private Label reportsPeakDayValueLabel;
    @FXML private TabPane reportsChartsTabPane;
    @FXML private BarChart<String, Number> attendanceBarChart;
    @FXML private PieChart ticketStatusPieChart;
    @FXML private BarChart<String, Number> ticketTypeBarChart;
    @FXML private LineChart<String, Number> registrationsLineChart;
    @FXML private TabPane adminTabPane;

    private final RootViewController root;
    private final EventAdminController controller;

    private OverviewTabHelper overviewHelper;
    private EventsTabHelper eventsHelper;
    private SessionsTabHelper sessionsHelper;
    private TicketsTabHelper ticketsHelper;
    private EventAdminReportsTabHelper reportsHelper;

    public EventAdminDashboardController(RootViewController root, EventAdminController controller) {
        this.root = root;
        this.controller = controller;
    }

    @FXML
    public void initialize() {
        Role role = LocalStorageUtil.getCurrentRoleOrAnonymous();
        if (!(role == Role.EVENT_ADMIN || role == Role.SYSTEM_ADMIN)) {
            new Alert(Alert.AlertType.WARNING, "Not authorized").showAndWait();
            if (root != null) root.showLandingView();
            return;
        }
        if (currentRoleLabel != null) {
            currentRoleLabel.setText(role.name());
        }

        overviewHelper = new OverviewTabHelper(
                controller,
                totalEventsLabel, activeSessionsLabel, totalRegistrationsLabel, upcomingEventsLabel,
                overviewEventTypeFilterComboBox, overviewEventStatusFilterComboBox,
                overviewEventSearchField, overviewEventsTableView,
                overviewEventIdCol,
                overviewEventNameCol, overviewEventTypeCol, overviewEventStatusCol, overviewEventStartCol, overviewEventEndCol, overviewEventLocationCol,
                overviewSessionCountCol, overviewRegistrationCountCol,
                overviewActiveTicketCountCol, overviewUsedTicketCountCol, overviewCancelledTicketCountCol,
                overviewPresenterCountCol, overviewTotalCapacityCol, overviewOccupancyPercentCol,
                this::loadAllEventsForCombos
        );
        eventsHelper = new EventsTabHelper(
                controller,
                eventTypeFilterComboBox, eventStatusFilterComboBox, eventSearchField,
                eventsTableView, eventNameCol, eventTypeCol, eventStartCol, eventEndCol, eventStatusCol, eventLocationCol,
                overviewHelper::loadOverviewMetrics,
                this::loadAllEventsForCombos
        );
        sessionsHelper = new SessionsTabHelper(
                controller,
                eventForSessionsComboBox, sessionsSearchField, sessionStatusFilterComboBox,
                sessionsTableView, sessionTitleCol, sessionDateTimeCol, sessionPresentersCol, sessionCapacityCol, sessionRegisteredCol, sessionAvailableCol,
                this::loadAllEventsForCombos,
                overviewHelper::loadOverviewMetrics
        );
        ticketsHelper = new TicketsTabHelper(
                controller,
                eventFilterForTicketsComboBox, sessionFilterForTicketsComboBox, ticketStatusFilterComboBox,
                ticketDateFromPicker, ticketDateToPicker, ticketSearchField,
                ticketsTableView, ticketIdCol, ticketAttendeeCol, ticketEventCol, ticketSessionCol, ticketStatusCol, ticketRegistrationDateCol,
                this::loadAllEventsForCombos,
                overviewHelper::loadOverviewMetrics
        );
        reportsHelper = new EventAdminReportsTabHelper(
                controller,
                reportsFromDatePicker, reportsToDatePicker, reportsEventFilterComboBox,
                reportsApplyButton, reportsClearButton, reportsRefreshButton, reportsExportCsvButton,
                reportsLoadingIndicator,
                reportsTotalAttendanceValueLabel, reportsAvgOccupancyValueLabel, reportsTotalTicketsValueLabel, reportsPeakDayValueLabel,
                reportsChartsTabPane,
                attendanceBarChart, ticketStatusPieChart, ticketTypeBarChart, registrationsLineChart
        );

        overviewHelper.init();
        eventsHelper.init();
        sessionsHelper.init();
        ticketsHelper.init();
        reportsHelper.init();

        // Setup tab selection listeners for lazy loading
        setupTabSelectionListeners();

        // Load Overview tab immediately (it's the default tab)
        if (adminTabPane != null && adminTabPane.getTabs().size() > 0) {
            Tab selectedTab = adminTabPane.getSelectionModel().getSelectedItem();
            if (selectedTab != null && "Overview".equals(selectedTab.getText())) {
                overviewHelper.refreshAsync();
                loadAllEventsForCombosAsync(); // Load events for combo boxes
            }
        }
    }

    private void setupTabSelectionListeners() {
        if (adminTabPane == null) return;

        // Overview tab - load immediately if selected
        Tab overviewTab = findTabByText("Overview");
        if (overviewTab != null) {
            overviewTab.selectedProperty().addListener((obs, wasSelected, isNowSelected) -> {
                if (isNowSelected && !overviewHelper.isLoaded()) {
                    overviewHelper.refreshAsync();
                    loadAllEventsForCombosAsync();
                }
            });
        }

        // Events tab - lazy load
        Tab eventsTab = findTabByText("Events");
        if (eventsTab != null) {
            eventsTab.selectedProperty().addListener((obs, wasSelected, isNowSelected) -> {
                if (isNowSelected && !eventsHelper.isLoaded()) {
                    eventsHelper.refreshAsync();
                }
            });
        }

        // Sessions tab - lazy load
        Tab sessionsTab = findTabByText("Sessions");
        if (sessionsTab != null) {
            sessionsTab.selectedProperty().addListener((obs, wasSelected, isNowSelected) -> {
                if (isNowSelected) {
                    // Sessions tab requires event combo to be loaded
                    if (!overviewHelper.isLoaded()) {
                        loadAllEventsForCombosAsync();
                    }
                    // Don't set isLoaded for sessions since it depends on event selection
                }
            });
        }

        // Tickets tab - lazy load
        Tab ticketsTab = findTabByText("Tickets");
        if (ticketsTab != null) {
            ticketsTab.selectedProperty().addListener((obs, wasSelected, isNowSelected) -> {
                if (isNowSelected && !ticketsHelper.isLoaded()) {
                    // Tickets tab requires event combo to be loaded
                    if (!overviewHelper.isLoaded()) {
                        loadAllEventsForCombosAsync();
                    }
                    // Don't set isLoaded for tickets since it depends on filters
                }
            });
        }

        // Reports tab - no lazy loading needed, it loads on demand
        Tab reportsTab = findTabByText("Reports");
        if (reportsTab != null) {
            reportsTab.selectedProperty().addListener((obs, wasSelected, isNowSelected) -> {
                if (isNowSelected && reportsHelper != null && !reportsHelper.isLoaded()) {
                    // Ensure event combos are loaded for the filter
                    loadAllEventsForCombosAsync();
                    reportsHelper.refreshAsync();
                }
            });
        }
    }

    private Tab findTabByText(String text) {
        if (adminTabPane == null) return null;
        return adminTabPane.getTabs().stream()
                .filter(tab -> text.equals(tab.getText()))
                .findFirst()
                .orElse(null);
    }

    private void loadAllEventsForCombosAsync() {
        javafx.concurrent.Task<List<EventViewModel>> task = new javafx.concurrent.Task<List<EventViewModel>>() {
            @Override
            protected List<EventViewModel> call() throws Exception {
                return controller.findEventsForAdmin(null, null, null).stream()
                        .map(EventViewModel::fromEvent)
                        .toList();
            }

            @Override
            protected void succeeded() {
                javafx.application.Platform.runLater(() -> {
                    ObservableList<EventViewModel> items = FXCollections.observableArrayList(getValue());
                    if (eventForSessionsComboBox != null) eventForSessionsComboBox.setItems(items);
                    if (eventFilterForTicketsComboBox != null) eventFilterForTicketsComboBox.setItems(items);
                    if (reportsEventFilterComboBox != null) reportsEventFilterComboBox.setItems(items);
                });
            }
        };
        new Thread(task).start();
    }

    private void loadAllEventsForCombos() {
        loadAllEventsForCombosAsync();
    }

    // ===== Overview actions =====
    @FXML
    private void onRefreshOverviewClicked() {
        overviewHelper.onRefreshOverviewClicked();
    }

    @FXML
    private void onRefreshOverviewEventsClicked() {
        overviewHelper.onRefreshOverviewEventsClicked();
    }

    @FXML
    private void onSearchOverviewEventsClicked() {
        overviewHelper.onSearchOverviewEventsClicked();
    }

    @FXML
    private void onClearOverviewEventFiltersClicked() {
        overviewHelper.onClearOverviewEventFiltersClicked();
    }

    // ===== Events tab actions =====
    @FXML
    private void onClearEventFiltersClicked() {
        eventsHelper.onClearEventFiltersClicked();
    }

    @FXML
    private void onRefreshEventsClicked() {
        eventsHelper.onRefreshEventsClicked();
    }

    @FXML
    private void onSearchEventsClicked() {
        eventsHelper.onSearchEventsClicked();
    }

    @FXML
    private void onAddEventClicked() {
        eventsHelper.onAddEventClicked();
    }

    @FXML
    private void onEditEventClicked() {
        eventsHelper.onEditEventClicked();
    }

    @FXML
    private void onDeleteEventClicked() {
        eventsHelper.onDeleteEventClicked();
    }

    // ===== Sessions tab actions =====
    @FXML
    private void onAddSessionClicked() {
        sessionsHelper.onAddSessionClicked();
    }

    @FXML
    private void onEditSessionClicked() {
        sessionsHelper.onEditSessionClicked();
    }

    @FXML
    private void onDeleteSessionClicked() {
        sessionsHelper.onDeleteSessionClicked();
    }

    @FXML
    private void onAssignPresenterClicked() {
        sessionsHelper.onAssignPresenterClicked();
    }

    @FXML
    private void onRefreshSessionsClicked() {
        sessionsHelper.onRefreshSessionsClicked();
    }

    @FXML
    private void onSearchSessionsClicked() {
        sessionsHelper.onSearchSessionsClicked();
    }

    @FXML
    private void onClearSessionFiltersClicked() {
        sessionsHelper.onClearSessionFiltersClicked();
    }

    @FXML
    private void onGenerateTicketsForSelectedSessionClicked() {
        sessionsHelper.onGenerateTicketsForSelectedSessionClicked();
    }

    @FXML
    private void loadSessionsForSelectedEvent() {
        sessionsHelper.loadSessionsForSelectedEvent();
    }

    // ===== Tickets tab actions =====
    @FXML
    private void onClearTicketFiltersClicked() {
        ticketsHelper.onClearTicketFiltersClicked();
    }

    @FXML
    private void onRefreshTicketsClicked() {
        ticketsHelper.onRefreshTicketsClicked();
    }

    @FXML
    private void onLoadTicketsClicked() {
        ticketsHelper.onLoadTicketsClicked();
    }

    @FXML
    private void onGenerateTicketsForSelectedEventClicked() {
        ticketsHelper.onGenerateTicketsForSelectedEventClicked();
    }

    @FXML
    private void onUpdateTicketStatusClicked() {
        ticketsHelper.onUpdateTicketStatusClicked();
    }

    // ===== Reports tab actions =====
    @FXML
    private void onReportsApplyClicked() {
        if (reportsHelper != null) reportsHelper.onApply();
    }

    @FXML
    private void onReportsClearClicked() {
        if (reportsHelper != null) reportsHelper.onClear();
    }

    @FXML
    private void onReportsRefreshClicked() {
        if (reportsHelper != null) reportsHelper.refreshAsync();
    }

    @FXML
    private void onReportsExportCsvClicked() {
        if (reportsHelper != null) reportsHelper.onExportCsv();
    }
}

