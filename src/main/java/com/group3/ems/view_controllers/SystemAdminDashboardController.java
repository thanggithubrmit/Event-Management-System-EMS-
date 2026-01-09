package com.group3.ems.view_controllers;

/**
 * @author group3
 */

import com.group3.ems.MainApp;
import com.group3.ems.controllers.SystemAdminController;
import com.group3.ems.models.enums.Role;
import com.group3.ems.utils.LocalStorageUtil;
import com.group3.ems.view_controllers.systemadmin.SysAuditTabHelper;
import com.group3.ems.view_controllers.systemadmin.SysEventsTabHelper;
import com.group3.ems.view_controllers.systemadmin.SysOverviewTabHelper;
import com.group3.ems.view_controllers.systemadmin.SysPersonsTabHelper;
import com.group3.ems.view_controllers.systemadmin.SysReportsTabHelper;
import com.group3.ems.view_controllers.systemadmin.SysSchedulesTabHelper;
import com.group3.ems.view_controllers.systemadmin.SysSessionsTabHelper;
import com.group3.ems.view_controllers.systemadmin.SysTicketsTabHelper;
import javafx.fxml.FXML;
import javafx.scene.control.*;

public class SystemAdminDashboardController {

    @FXML
    private TabPane adminTabPane;

    @FXML
    private Label currentRoleLabel;

    // Overview Tab
    @FXML private Label totalUsersLabel;
    @FXML private Label totalEventsLabel;
    @FXML private Label totalTicketsLabel;
    @FXML private Label totalSessionsLabel;
    @FXML private Label attendeesCountLabel;
    @FXML private Label presentersCountLabel;
    @FXML private Label eventAdminsCountLabel;
    @FXML private Label systemAdminsCountLabel;
    @FXML private Label scheduledEventsLabel;
    @FXML private Label ongoingEventsLabel;
    @FXML private Label completedEventsLabel;
    @FXML private Label cancelledEventsLabel;
    @FXML private Button refreshOverviewButton;
    @FXML private ProgressIndicator overviewLoadingIndicator;
    @FXML private javafx.scene.chart.PieChart eventsByStatusPieChart;
    @FXML private javafx.scene.chart.BarChart<String, Number> usersByRoleBarChart;
    @FXML private TableView<com.group3.ems.models.AuditLog> recentActivityTableView;
    @FXML private TableColumn<com.group3.ems.models.AuditLog, String> recentActivityTimestampCol;
    @FXML private TableColumn<com.group3.ems.models.AuditLog, Long> recentActivityActorCol;
    @FXML private TableColumn<com.group3.ems.models.AuditLog, String> recentActivityActionCol;
    @FXML private TableColumn<com.group3.ems.models.AuditLog, String> recentActivityEntityTypeCol;
    @FXML private TableColumn<com.group3.ems.models.AuditLog, Long> recentActivityEntityIdCol;
    @FXML private TableColumn<com.group3.ems.models.AuditLog, String> recentActivityDetailsCol;

    // Persons Tab
    @FXML private TextField personSearchField;
    @FXML private ComboBox<Role> personRoleFilterComboBox;
    @FXML private Button personSearchButton;
    @FXML private Button personClearFiltersButton;
    @FXML private Button personRefreshButton;
    @FXML private Button personCreateButton;
    @FXML private Button personEditButton;
    @FXML private Button personDeleteButton;
    @FXML private TableView<com.group3.ems.models.Person> personsTableView;
    @FXML private TableColumn<com.group3.ems.models.Person, Long> personIdCol;
    @FXML private TableColumn<com.group3.ems.models.Person, String> personNameCol;
    @FXML private TableColumn<com.group3.ems.models.Person, String> personUsernameCol;
    @FXML private TableColumn<com.group3.ems.models.Person, String> personEmailCol;
    @FXML private TableColumn<com.group3.ems.models.Person, String> personRoleCol;

    // Events Tab
    @FXML private TextField eventSearchField;
    @FXML private ComboBox<com.group3.ems.models.enums.EventStatus> eventStatusFilterComboBox;
    @FXML private ComboBox<com.group3.ems.models.enums.EventType> eventTypeFilterComboBox;
    @FXML private Button eventSearchButton;
    @FXML private Button eventClearFiltersButton;
    @FXML private Button eventRefreshButton;
    @FXML private Button eventCreateButton;
    @FXML private Button eventEditButton;
    @FXML private Button eventDeleteButton;
    @FXML private TableView<com.group3.ems.models.Event> eventsTableView;
    @FXML private TableColumn<com.group3.ems.models.Event, Long> eventIdCol;
    @FXML private TableColumn<com.group3.ems.models.Event, String> eventNameCol;
    @FXML private TableColumn<com.group3.ems.models.Event, String> eventTypeCol;
    @FXML private TableColumn<com.group3.ems.models.Event, String> eventStatusCol;
    @FXML private TableColumn<com.group3.ems.models.Event, String> eventStartCol;
    @FXML private TableColumn<com.group3.ems.models.Event, String> eventLocationCol;

    // Sessions Tab
    @FXML private TextField sessionSearchField;
    @FXML private ComboBox<com.group3.ems.models.Event> sessionEventFilterComboBox;
    @FXML private ComboBox<com.group3.ems.models.enums.SessionStatus> sessionStatusFilterComboBox;
    @FXML private Button sessionSearchButton;
    @FXML private Button sessionClearFiltersButton;
    @FXML private Button sessionRefreshButton;
    @FXML private Button sessionCreateButton;
    @FXML private Button sessionEditButton;
    @FXML private Button sessionDeleteButton;
    @FXML private Button sessionAssignPresenterButton;
    @FXML private Button sessionRemovePresenterButton;
    @FXML private TableView<com.group3.ems.models.Session> sessionsTableView;
    @FXML private TableColumn<com.group3.ems.models.Session, Long> sessionIdCol;
    @FXML private TableColumn<com.group3.ems.models.Session, String> sessionTitleCol;
    @FXML private TableColumn<com.group3.ems.models.Session, Long> sessionEventIdCol;
    @FXML private TableColumn<com.group3.ems.models.Session, String> sessionStatusCol;
    @FXML private TableColumn<com.group3.ems.models.Session, Integer> sessionCapacityCol;
    @FXML private TableColumn<com.group3.ems.models.Session, String> sessionBasePriceCol;
    @FXML private TableColumn<com.group3.ems.models.Session, String> sessionVenueCol;

    // Tickets Tab
    @FXML private TextField ticketSearchField;
    @FXML private ComboBox<com.group3.ems.models.enums.TicketStatus> ticketStatusFilterComboBox;
    @FXML private ComboBox<com.group3.ems.models.enums.TicketType> ticketTypeFilterComboBox;
    @FXML private Button ticketSearchButton;
    @FXML private Button ticketClearFiltersButton;
    @FXML private Button ticketRefreshButton;
    @FXML private Button ticketCreateButton;
    @FXML private Button ticketEditButton;
    @FXML private Button ticketDeleteButton;
    @FXML private TableView<com.group3.ems.models.Ticket> ticketsTableView;
    @FXML private TableColumn<com.group3.ems.models.Ticket, Long> ticketIdCol;
    @FXML private TableColumn<com.group3.ems.models.Ticket, Long> ticketSessionIdCol;
    @FXML private TableColumn<com.group3.ems.models.Ticket, Long> ticketAttendeeIdCol;
    @FXML private TableColumn<com.group3.ems.models.Ticket, String> ticketStatusCol;
    @FXML private TableColumn<com.group3.ems.models.Ticket, String> ticketTypeCol;
    @FXML private TableColumn<com.group3.ems.models.Ticket, String> ticketPriceCol;

    // Schedules Tab
    @FXML private TextField scheduleSearchField;
    @FXML private Button scheduleSearchButton;
    @FXML private Button scheduleClearFiltersButton;
    @FXML private Button scheduleRefreshButton;
    @FXML private Button scheduleCreateButton;
    @FXML private Button scheduleEditButton;
    @FXML private Button scheduleDeleteButton;
    @FXML private TableView<com.group3.ems.models.Schedule> schedulesTableView;
    @FXML private TableColumn<com.group3.ems.models.Schedule, Long> scheduleIdCol;
    @FXML private TableColumn<com.group3.ems.models.Schedule, Long> scheduleAttendeeIdCol;
    @FXML private TableColumn<com.group3.ems.models.Schedule, Long> scheduleSessionIdCol;
    @FXML private TableColumn<com.group3.ems.models.Schedule, String> scheduleCreatedAtCol;

    // Audit Log Tab
    @FXML private DatePicker auditLogDateFromPicker;
    @FXML private DatePicker auditLogDateToPicker;
    @FXML private TextField auditLogActorField;
    @FXML private ComboBox<String> auditLogEntityTypeComboBox;
    @FXML private ComboBox<String> auditLogActionTypeComboBox;
    @FXML private TextField auditLogEntityIdField;
    @FXML private Button searchAuditLogsButton;
    @FXML private Button clearAuditLogFiltersButton;
    @FXML private Button refreshAuditLogsButton;
    @FXML private Button exportAuditLogCsvButton;
    @FXML private ProgressIndicator auditLogLoadingIndicator;
    @FXML private TableView<com.group3.ems.models.AuditLog> auditLogsTableView;
    @FXML private TableColumn<com.group3.ems.models.AuditLog, Long> auditLogIdCol;
    @FXML private TableColumn<com.group3.ems.models.AuditLog, String> auditLogTimestampCol;
    @FXML private TableColumn<com.group3.ems.models.AuditLog, Long> auditLogActorCol;
    @FXML private TableColumn<com.group3.ems.models.AuditLog, String> auditLogActionTypeCol;
    @FXML private TableColumn<com.group3.ems.models.AuditLog, String> auditLogEntityTypeCol;
    @FXML private TableColumn<com.group3.ems.models.AuditLog, Long> auditLogEntityIdCol;
    @FXML private TableColumn<com.group3.ems.models.AuditLog, String> auditLogDetailsCol;
    @FXML private TableColumn<com.group3.ems.models.AuditLog, Void> auditLogViewCol;

    // Global Reports Tab
    @FXML private ComboBox<com.group3.ems.view_models.reports.GlobalReportType> globalReportTypeComboBox;
    @FXML private DatePicker globalReportFromDatePicker;
    @FXML private DatePicker globalReportToDatePicker;
    @FXML private Button globalReportLast7Button;
    @FXML private Button globalReportLast30Button;
    @FXML private Button globalReportLast90Button;
    @FXML private Button globalReportAllTimeButton;
    @FXML private Button generateGlobalReportButton;
    @FXML private Button refreshGlobalReportsButton;
    @FXML private Button exportGlobalReportCsvButton;
    @FXML private javafx.scene.layout.HBox globalReportsKpiRow;
    @FXML private Label globalReportsEmptyLabel;
    @FXML private TabPane globalReportsContentTabPane;

    @FXML private TableView<com.group3.ems.view_models.reports.GlobalReportResult.SummaryRow> globalReportsSummaryTableView;
    @FXML private TableColumn<com.group3.ems.view_models.reports.GlobalReportResult.SummaryRow, String> globalReportsSummaryMetricCol;
    @FXML private TableColumn<com.group3.ems.view_models.reports.GlobalReportResult.SummaryRow, String> globalReportsSummaryValueCol;

    @FXML private javafx.scene.chart.PieChart globalReportsPieChart1;
    @FXML private javafx.scene.chart.PieChart globalReportsPieChart2;
    @FXML private javafx.scene.chart.BarChart<String, Number> globalReportsBarChart;
    @FXML private javafx.scene.chart.LineChart<String, Number> globalReportsLineChart;

    @FXML private TableView<java.util.Map<String, Object>> globalReportsDetailsTableView;

    @FXML private javafx.scene.layout.VBox globalReportsLoadingOverlay;
    @FXML private ProgressIndicator globalReportsLoadingIndicator;
    @FXML private Label globalReportsLoadingLabel;

    private SystemAdminController controller;
    private RootViewController root;

    private SysOverviewTabHelper overviewHelper;
    private SysPersonsTabHelper personsHelper;
    private SysEventsTabHelper eventsHelper;
    private SysSessionsTabHelper sessionsHelper;
    private SysTicketsTabHelper ticketsHelper;
    private SysSchedulesTabHelper schedulesHelper;
    private SysAuditTabHelper auditHelper;
    private SysReportsTabHelper reportsHelper;

    public void setController(SystemAdminController controller) {
        this.controller = controller;
    }

    public SystemAdminDashboardController() {
        // Default constructor for FXML
    }

    public SystemAdminDashboardController(RootViewController root, SystemAdminController controller) {
        this.root = root;
        this.controller = controller;
    }

    @FXML
    public void initialize() {
        Role role = LocalStorageUtil.getCurrentRoleOrAnonymous();
        if (role != Role.SYSTEM_ADMIN) {
            new Alert(Alert.AlertType.WARNING, "Not authorized").showAndWait();
            if (root != null) root.showLandingView();
            return;
        }

        if (currentRoleLabel != null) {
            currentRoleLabel.setText(role.name());
        }

        if (controller == null) {
            controller = MainApp.getAppConfig().getSystemAdminController();
        }

        // Initialize tab helpers
        overviewHelper = new SysOverviewTabHelper(
                controller,
                totalUsersLabel, totalEventsLabel, totalTicketsLabel, totalSessionsLabel,
                attendeesCountLabel, presentersCountLabel, eventAdminsCountLabel, systemAdminsCountLabel,
                scheduledEventsLabel, ongoingEventsLabel, completedEventsLabel, cancelledEventsLabel,
                eventsByStatusPieChart, usersByRoleBarChart, overviewLoadingIndicator,
                recentActivityTableView, recentActivityTimestampCol, recentActivityActorCol,
                recentActivityActionCol, recentActivityEntityTypeCol, recentActivityEntityIdCol, recentActivityDetailsCol
        );

        personsHelper = new SysPersonsTabHelper(
                controller,
                personsTableView, personIdCol, personNameCol, personUsernameCol, personEmailCol, personRoleCol,
                personSearchField, personRoleFilterComboBox,
                personSearchButton, personClearFiltersButton, personRefreshButton,
                personCreateButton, personEditButton, personDeleteButton
        );

        eventsHelper = new SysEventsTabHelper(
                controller,
                eventsTableView, eventIdCol, eventNameCol, eventTypeCol, eventStatusCol, eventStartCol, eventLocationCol,
                eventSearchField, eventStatusFilterComboBox, eventTypeFilterComboBox,
                eventSearchButton, eventClearFiltersButton, eventRefreshButton,
                eventCreateButton, eventEditButton, eventDeleteButton
        );

        sessionsHelper = new SysSessionsTabHelper(
                controller,
                sessionsTableView, sessionIdCol, sessionTitleCol, sessionEventIdCol, sessionStatusCol, sessionCapacityCol, sessionBasePriceCol, sessionVenueCol,
                sessionSearchField, sessionEventFilterComboBox, sessionStatusFilterComboBox,
                sessionSearchButton, sessionClearFiltersButton, sessionRefreshButton,
                sessionCreateButton, sessionEditButton, sessionDeleteButton,
                sessionAssignPresenterButton, sessionRemovePresenterButton
        );

        ticketsHelper = new SysTicketsTabHelper(
                controller,
                ticketsTableView, ticketIdCol, ticketSessionIdCol, ticketAttendeeIdCol, ticketStatusCol, ticketTypeCol, ticketPriceCol,
                ticketSearchField, ticketStatusFilterComboBox, ticketTypeFilterComboBox,
                ticketSearchButton, ticketClearFiltersButton, ticketRefreshButton,
                ticketCreateButton, ticketEditButton, ticketDeleteButton
        );

        schedulesHelper = new SysSchedulesTabHelper(
                controller,
                schedulesTableView, scheduleIdCol, scheduleAttendeeIdCol, scheduleSessionIdCol, scheduleCreatedAtCol,
                scheduleSearchField,
                scheduleSearchButton, scheduleClearFiltersButton, scheduleRefreshButton,
                scheduleCreateButton, scheduleEditButton, scheduleDeleteButton
        );

        auditHelper = new SysAuditTabHelper(
                controller,
                auditLogDateFromPicker, auditLogDateToPicker, auditLogActorField,
                auditLogEntityTypeComboBox, auditLogActionTypeComboBox, auditLogEntityIdField,
                auditLogsTableView, auditLogIdCol, auditLogTimestampCol, auditLogActorCol,
                auditLogActionTypeCol, auditLogEntityTypeCol, auditLogEntityIdCol, auditLogDetailsCol,
                auditLogViewCol,
                auditLogLoadingIndicator
        );

        reportsHelper = new SysReportsTabHelper(
                controller,
                globalReportTypeComboBox,
                globalReportFromDatePicker,
                globalReportToDatePicker,
                globalReportLast7Button,
                globalReportLast30Button,
                globalReportLast90Button,
                globalReportAllTimeButton,
                globalReportsKpiRow,
                globalReportsEmptyLabel,
                globalReportsSummaryTableView,
                globalReportsSummaryMetricCol,
                globalReportsSummaryValueCol,
                globalReportsPieChart1,
                globalReportsPieChart2,
                globalReportsBarChart,
                globalReportsLineChart,
                globalReportsDetailsTableView,
                globalReportsLoadingOverlay,
                globalReportsLoadingIndicator,
                globalReportsLoadingLabel
        );

        // Initialize all helpers (no refresh calls in init)
        overviewHelper.init();
        personsHelper.init();
        eventsHelper.init();
        sessionsHelper.init();
        ticketsHelper.init();
        schedulesHelper.init();
        auditHelper.init();
        reportsHelper.init();

        // Setup tab selection listeners for lazy loading
        setupTabSelectionListeners();

        // Load Overview tab immediately (it's the default tab)
        if (adminTabPane != null && adminTabPane.getTabs().size() > 0) {
            Tab selectedTab = adminTabPane.getSelectionModel().getSelectedItem();
            if (selectedTab != null && "Overview".equals(selectedTab.getText())) {
                overviewHelper.refreshAsync();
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
                }
            });
        }

        // Persons tab - lazy load
        Tab personsTab = findTabByText("Persons");
        if (personsTab != null) {
            personsTab.selectedProperty().addListener((obs, wasSelected, isNowSelected) -> {
                if (isNowSelected && !personsHelper.isLoaded()) {
                    personsHelper.refreshAsync();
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
                if (isNowSelected && !sessionsHelper.isLoaded()) {
                    sessionsHelper.refreshAsync();
                }
            });
        }

        // Tickets tab - lazy load
        Tab ticketsTab = findTabByText("Tickets");
        if (ticketsTab != null) {
            ticketsTab.selectedProperty().addListener((obs, wasSelected, isNowSelected) -> {
                if (isNowSelected && !ticketsHelper.isLoaded()) {
                    ticketsHelper.refreshAsync();
                }
            });
        }

        // Schedules tab - lazy load
        Tab schedulesTab = findTabByText("Schedules");
        if (schedulesTab != null) {
            schedulesTab.selectedProperty().addListener((obs, wasSelected, isNowSelected) -> {
                if (isNowSelected && !schedulesHelper.isLoaded()) {
                    schedulesHelper.refreshAsync();
                }
            });
        }

        // Audit Log tab - lazy load
        Tab auditLogTab = findTabByText("Audit Log");
        if (auditLogTab != null) {
            auditLogTab.selectedProperty().addListener((obs, wasSelected, isNowSelected) -> {
                if (isNowSelected && !auditHelper.isLoaded()) {
                    auditHelper.refreshAsync();
                }
            });
        }

        // Global Reports tab - no DB loading needed, it's already handled
    }

    private Tab findTabByText(String text) {
        if (adminTabPane == null) return null;
        return adminTabPane.getTabs().stream()
                .filter(tab -> text.equals(tab.getText()))
                .findFirst()
                .orElse(null);
    }

    // ===== Overview Tab Actions =====
    @FXML
    private void onRefreshOverviewClicked() {
        if (overviewHelper != null) {
            overviewHelper.refreshAsync();
        }
    }


    // ===== Audit Log Tab Actions =====
    @FXML
    private void onSearchAuditLogsClicked() {
        if (auditHelper != null) {
            auditHelper.loadAuditLogsAsync();
        }
    }

    @FXML
    private void onClearAuditLogFiltersClicked() {
        if (auditHelper != null) {
            auditHelper.onClearFilters();
        }
    }

    @FXML
    private void onRefreshAuditLogsClicked() {
        if (auditHelper != null) {
            auditHelper.refreshAsync();
        }
    }

    @FXML
    private void onExportAuditLogCsvClicked() {
        if (auditHelper != null) {
            auditHelper.onExportCsvClicked();
        }
    }

    // ===== Global Reports Tab Actions =====
    @FXML
    private void onGenerateGlobalReportClicked() {
        if (reportsHelper != null) {
            reportsHelper.onGenerateReportClicked();
        }
    }

    @FXML
    private void onRefreshGlobalReportsClicked() {
        if (reportsHelper != null) {
            reportsHelper.refresh();
        }
    }

    @FXML
    private void onExportGlobalReportCsvClicked() {
        if (reportsHelper != null) {
            reportsHelper.onExportCsvClicked();
        }
    }
}
