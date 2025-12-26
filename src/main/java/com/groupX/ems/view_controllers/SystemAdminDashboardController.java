package com.groupX.ems.view_controllers;

/**
 * @author 13
 */

import com.groupX.ems.MainApp;
import com.groupX.ems.controllers.SystemAdminController;
import com.groupX.ems.models.enums.Role;
import com.groupX.ems.utils.LocalStorageUtil;
import com.groupX.ems.view_controllers.systemadmin.SysAuditTabHelper;
import com.groupX.ems.view_controllers.systemadmin.SysEntitiesTabHelper;
import com.groupX.ems.view_controllers.systemadmin.SysOverviewTabHelper;
import com.groupX.ems.view_controllers.systemadmin.SysReportsTabHelper;
import com.groupX.ems.view_controllers.systemadmin.SysUsersTabHelper;
import javafx.fxml.FXML;
import javafx.scene.control.*;

public class SystemAdminDashboardController {

    @FXML
    private Label currentRoleLabel;

    // Overview Tab
    @FXML private Label totalUsersLabel;
    @FXML private Label totalEventsLabel;
    @FXML private Label totalTicketsLabel;
    @FXML private Label activeTicketsLabel;
    @FXML private Label attendeesCountLabel;
    @FXML private Label presentersCountLabel;
    @FXML private Label eventAdminsCountLabel;
    @FXML private Label systemAdminsCountLabel;
    @FXML private Label scheduledEventsLabel;
    @FXML private Label ongoingEventsLabel;
    @FXML private Label completedEventsLabel;
    @FXML private Label cancelledEventsLabel;
    @FXML private Button refreshOverviewButton;
    @FXML private TableView<com.groupX.ems.models.AuditLog> recentActivityTableView;
    @FXML private TableColumn<com.groupX.ems.models.AuditLog, String> recentActivityTimestampCol;
    @FXML private TableColumn<com.groupX.ems.models.AuditLog, Long> recentActivityActorCol;
    @FXML private TableColumn<com.groupX.ems.models.AuditLog, String> recentActivityActionCol;
    @FXML private TableColumn<com.groupX.ems.models.AuditLog, String> recentActivityEntityTypeCol;
    @FXML private TableColumn<com.groupX.ems.models.AuditLog, Long> recentActivityEntityIdCol;
    @FXML private TableColumn<com.groupX.ems.models.AuditLog, String> recentActivityDetailsCol;

    // Users Tab
    @FXML private ComboBox<Role> userRoleFilterComboBox;
    @FXML private TextField userSearchField;
    @FXML private Button searchUsersButton;
    @FXML private Button clearUserFiltersButton;
    @FXML private Button refreshUsersButton;
    @FXML private TableView<com.groupX.ems.view_models.UserProfileViewModel> usersTableView;
    @FXML private TableColumn<com.groupX.ems.view_models.UserProfileViewModel, Long> userIdCol;
    @FXML private TableColumn<com.groupX.ems.view_models.UserProfileViewModel, String> userFullNameCol;
    @FXML private TableColumn<com.groupX.ems.view_models.UserProfileViewModel, String> userUsernameCol;
    @FXML private TableColumn<com.groupX.ems.view_models.UserProfileViewModel, String> userEmailCol;
    @FXML private TableColumn<com.groupX.ems.view_models.UserProfileViewModel, String> userRoleCol;
    @FXML private Button viewDetailsButton;
    @FXML private Button changeRoleButton;

    // Entities Tab
    @FXML private TabPane entitiesSubTabPane;
    @FXML private TableView<com.groupX.ems.models.Person> personsTableView;
    @FXML private TableColumn<com.groupX.ems.models.Person, Long> personIdCol;
    @FXML private TableColumn<com.groupX.ems.models.Person, String> personNameCol;
    @FXML private TableColumn<com.groupX.ems.models.Person, String> personUsernameCol;
    @FXML private TableColumn<com.groupX.ems.models.Person, String> personEmailCol;
    @FXML private TableColumn<com.groupX.ems.models.Person, String> personRoleCol;
    @FXML private Button refreshPersonsButton;
    @FXML private TableView<com.groupX.ems.models.Event> eventsEntityTableView;
    @FXML private TableColumn<com.groupX.ems.models.Event, Long> eventIdCol;
    @FXML private TableColumn<com.groupX.ems.models.Event, String> eventNameCol;
    @FXML private TableColumn<com.groupX.ems.models.Event, String> eventTypeCol;
    @FXML private TableColumn<com.groupX.ems.models.Event, String> eventStatusCol;
    @FXML private TableColumn<com.groupX.ems.models.Event, String> eventStartCol;
    @FXML private TableColumn<com.groupX.ems.models.Event, String> eventLocationCol;
    @FXML private Button refreshEventsEntityButton;
    @FXML private TableView<com.groupX.ems.models.Session> sessionsEntityTableView;
    @FXML private TableColumn<com.groupX.ems.models.Session, Long> sessionIdCol;
    @FXML private TableColumn<com.groupX.ems.models.Session, String> sessionTitleCol;
    @FXML private TableColumn<com.groupX.ems.models.Session, Long> sessionEventIdCol;
    @FXML private TableColumn<com.groupX.ems.models.Session, String> sessionStatusCol;
    @FXML private TableColumn<com.groupX.ems.models.Session, Integer> sessionCapacityCol;
    @FXML private TableColumn<com.groupX.ems.models.Session, String> sessionVenueCol;
    @FXML private Button refreshSessionsEntityButton;
    @FXML private TableView<com.groupX.ems.models.Ticket> ticketsEntityTableView;
    @FXML private TableColumn<com.groupX.ems.models.Ticket, Long> ticketIdCol;
    @FXML private TableColumn<com.groupX.ems.models.Ticket, Long> ticketSessionIdCol;
    @FXML private TableColumn<com.groupX.ems.models.Ticket, Long> ticketAttendeeIdCol;
    @FXML private TableColumn<com.groupX.ems.models.Ticket, String> ticketStatusCol;
    @FXML private TableColumn<com.groupX.ems.models.Ticket, String> ticketTypeCol;
    @FXML private TableColumn<com.groupX.ems.models.Ticket, String> ticketPriceCol;
    @FXML private Button refreshTicketsEntityButton;
    @FXML private TableView<com.groupX.ems.models.Schedule> schedulesTableView;
    @FXML private TableColumn<com.groupX.ems.models.Schedule, Long> scheduleIdCol;
    @FXML private TableColumn<com.groupX.ems.models.Schedule, Long> scheduleAttendeeIdCol;
    @FXML private TableColumn<com.groupX.ems.models.Schedule, Long> scheduleSessionIdCol;
    @FXML private TableColumn<com.groupX.ems.models.Schedule, String> scheduleCreatedAtCol;
    @FXML private Button refreshSchedulesButton;

    // Audit Log Tab
    @FXML private DatePicker auditLogDateFromPicker;
    @FXML private DatePicker auditLogDateToPicker;
    @FXML private TextField auditLogActorField;
    @FXML private ComboBox<String> auditLogEntityTypeComboBox;
    @FXML private ComboBox<String> auditLogActionTypeComboBox;
    @FXML private Button searchAuditLogsButton;
    @FXML private Button clearAuditLogFiltersButton;
    @FXML private Button refreshAuditLogsButton;
    @FXML private Button exportAuditLogCsvButton;
    @FXML private TableView<com.groupX.ems.models.AuditLog> auditLogsTableView;
    @FXML private TableColumn<com.groupX.ems.models.AuditLog, Long> auditLogIdCol;
    @FXML private TableColumn<com.groupX.ems.models.AuditLog, String> auditLogTimestampCol;
    @FXML private TableColumn<com.groupX.ems.models.AuditLog, Long> auditLogActorCol;
    @FXML private TableColumn<com.groupX.ems.models.AuditLog, String> auditLogActionTypeCol;
    @FXML private TableColumn<com.groupX.ems.models.AuditLog, String> auditLogEntityTypeCol;
    @FXML private TableColumn<com.groupX.ems.models.AuditLog, Long> auditLogEntityIdCol;
    @FXML private TableColumn<com.groupX.ems.models.AuditLog, String> auditLogDetailsCol;

    // Global Reports Tab
    @FXML private ComboBox<String> globalReportTypeComboBox;
    @FXML private Button generateGlobalReportButton;
    @FXML private Button refreshGlobalReportsButton;
    @FXML private TableView<com.groupX.ems.view_models.ReportRowViewModel> globalReportsTableView;
    @FXML private TableColumn<com.groupX.ems.view_models.ReportRowViewModel, String> globalReportCol1;
    @FXML private TableColumn<com.groupX.ems.view_models.ReportRowViewModel, String> globalReportCol2;
    @FXML private TableColumn<com.groupX.ems.view_models.ReportRowViewModel, String> globalReportCol3;
    @FXML private Button exportGlobalReportCsvButton;

    private SystemAdminController controller;
    private RootViewController root;

    private SysOverviewTabHelper overviewHelper;
    private SysUsersTabHelper usersHelper;
    private SysEntitiesTabHelper entitiesHelper;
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
                totalUsersLabel, totalEventsLabel, totalTicketsLabel, activeTicketsLabel,
                attendeesCountLabel, presentersCountLabel, eventAdminsCountLabel, systemAdminsCountLabel,
                scheduledEventsLabel, ongoingEventsLabel, completedEventsLabel, cancelledEventsLabel,
                recentActivityTableView, recentActivityTimestampCol, recentActivityActorCol,
                recentActivityActionCol, recentActivityEntityTypeCol, recentActivityEntityIdCol, recentActivityDetailsCol
        );

        usersHelper = new SysUsersTabHelper(
                controller,
                userRoleFilterComboBox, userSearchField,
                usersTableView, userIdCol, userFullNameCol, userUsernameCol, userEmailCol, userRoleCol,
                viewDetailsButton
        );

        entitiesHelper = new SysEntitiesTabHelper(
                controller,
                personsTableView, personIdCol, personNameCol, personUsernameCol, personEmailCol, personRoleCol,
                eventsEntityTableView, eventIdCol, eventNameCol, eventTypeCol, eventStatusCol, eventStartCol, eventLocationCol,
                sessionsEntityTableView, sessionIdCol, sessionTitleCol, sessionEventIdCol, sessionStatusCol, sessionCapacityCol, sessionVenueCol,
                ticketsEntityTableView, ticketIdCol, ticketSessionIdCol, ticketAttendeeIdCol, ticketStatusCol, ticketTypeCol, ticketPriceCol,
                schedulesTableView, scheduleIdCol, scheduleAttendeeIdCol, scheduleSessionIdCol, scheduleCreatedAtCol
        );

        auditHelper = new SysAuditTabHelper(
                controller,
                auditLogDateFromPicker, auditLogDateToPicker, auditLogActorField, auditLogEntityTypeComboBox, auditLogActionTypeComboBox,
                auditLogsTableView, auditLogIdCol, auditLogTimestampCol, auditLogActorCol,
                auditLogActionTypeCol, auditLogEntityTypeCol, auditLogEntityIdCol, auditLogDetailsCol,
                exportAuditLogCsvButton
        );

        reportsHelper = new SysReportsTabHelper(
                controller,
                globalReportTypeComboBox, globalReportsTableView,
                globalReportCol1, globalReportCol2, globalReportCol3
        );

        // Initialize all helpers
        overviewHelper.init();
        usersHelper.init();
        entitiesHelper.init();
        auditHelper.init();
        reportsHelper.init();
    }

    // ===== Overview Tab Actions =====
    @FXML
    private void onRefreshOverviewClicked() {
        if (overviewHelper != null) {
            overviewHelper.refresh();
        }
    }

    // ===== Users Tab Actions =====
    @FXML
    private void onSearchUsersClicked() {
        if (usersHelper != null) {
            usersHelper.loadUsers();
        }
    }

    @FXML
    private void onClearUserFiltersClicked() {
        if (usersHelper != null) {
            usersHelper.onClearFilters();
        }
    }

    @FXML
    private void onRefreshUsersClicked() {
        if (usersHelper != null) {
            usersHelper.refresh();
        }
    }

    @FXML
    private void onViewDetailsClicked() {
        if (usersHelper != null) {
            usersHelper.onViewDetailsClicked();
        }
    }

    @FXML
    private void onChangeRoleClicked() {
        if (usersHelper != null) {
            usersHelper.onChangeRoleClicked();
        }
    }

    // ===== Entities Tab Actions =====
    @FXML
    private void onRefreshPersonsClicked() {
        if (entitiesHelper != null) {
            entitiesHelper.refreshPersons();
        }
    }

    @FXML
    private void onRefreshEventsEntityClicked() {
        if (entitiesHelper != null) {
            entitiesHelper.refreshEvents();
        }
    }

    @FXML
    private void onRefreshSessionsEntityClicked() {
        if (entitiesHelper != null) {
            entitiesHelper.refreshSessions();
        }
    }

    @FXML
    private void onRefreshTicketsEntityClicked() {
        if (entitiesHelper != null) {
            entitiesHelper.refreshTickets();
        }
    }

    @FXML
    private void onRefreshSchedulesClicked() {
        if (entitiesHelper != null) {
            entitiesHelper.refreshSchedules();
        }
    }

    // ===== Audit Log Tab Actions =====
    @FXML
    private void onSearchAuditLogsClicked() {
        if (auditHelper != null) {
            auditHelper.loadAuditLogs();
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
            auditHelper.refresh();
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
