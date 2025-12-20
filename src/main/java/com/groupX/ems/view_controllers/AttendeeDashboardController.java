package com.groupX.ems.view_controllers;

import java.time.LocalDate;
import java.util.List;

import com.groupX.ems.controllers.AttendeeController;
import com.groupX.ems.models.enums.TicketStatus;
import com.groupX.ems.models.enums.TicketType;
import com.groupX.ems.utils.LocalStorageUtil;
import com.groupX.ems.view_models.EventViewModel;
import com.groupX.ems.view_models.SessionViewModel;
import com.groupX.ems.view_models.TicketViewModel;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;

/**
 * @author 13
 */
public class AttendeeDashboardController {

    @FXML
    private Label welcomeLabel;

    // --- Navbar ---
    @FXML
    private NavbarController navbarController;

    // --- View Containers (StackPane Switching) ---
    @FXML
    private VBox eventsView;
    @FXML
    private VBox sessionsView;
    @FXML
    private Label selectedEventLabel;

    // --- Events Table ---
    @FXML
    private TableView<EventViewModel> eventsTable;
    @FXML
    private TableColumn<EventViewModel, String> colEventName;
    @FXML
    private TableColumn<EventViewModel, String> colEventVenue;
    @FXML
    private TableColumn<EventViewModel, LocalDate> colEventDate;

    // --- Sessions Table ---
    @FXML
    private TableView<SessionViewModel> sessionsTable;
    @FXML
    private TableColumn<SessionViewModel, String> colSessionTitle;
    @FXML
    private TableColumn<SessionViewModel, String> colSessionVenue;
    @FXML
    private TableColumn<SessionViewModel, String> colSessionTime;

    // --- Tickets Filter Controls ---
    @FXML
    private ComboBox<TicketType> filterType;
    @FXML
    private ComboBox<TicketStatus> filterStatus;
    @FXML
    private DatePicker filterDate;

    // --- Tickets Table ---
    @FXML
    private TableView<TicketViewModel> ticketsTable;
    @FXML
    private TableColumn<TicketViewModel, String> colTicketCode;
    @FXML
    private TableColumn<TicketViewModel, String> colTicketSession;
    @FXML
    private TableColumn<TicketViewModel, String> colTicketStatus;
    @FXML
    private TableColumn<TicketViewModel, Number> colTicketPrice;

    private AttendeeController attendeeController;
    private long currentUserId;

    /**
     * Setter for Dependency Injection (called by RootViewController/AppConfig).
     */
    public void setAttendeeController(AttendeeController attendeeController) {
        this.attendeeController = attendeeController;
        loadData();
    }

    @FXML
    public void initialize() {

        // Initialize Navbar to update "Login/Logout" state
        if (navbarController != null) {
            navbarController.refreshUserState();
        }

        // Setup Event Columns
        colEventName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colEventVenue.setCellValueFactory(new PropertyValueFactory<>("location"));
        colEventDate.setCellValueFactory(new PropertyValueFactory<>("dateRange"));
        // Setup Session Columns
        colSessionTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        colSessionVenue.setCellValueFactory(new PropertyValueFactory<>("venue"));
        colSessionTime.setCellValueFactory(new PropertyValueFactory<>("timeRangeText"));

        // Setup Ticket Columns
        colTicketCode.setCellValueFactory(new PropertyValueFactory<>("ticketCode"));
        colTicketSession.setCellValueFactory(new PropertyValueFactory<>("sessionTitle"));
        colTicketStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colTicketPrice.setCellValueFactory(new PropertyValueFactory<>("price"));

        // --- Setup Filters ---
        if (filterType != null) {
            filterType.setItems(FXCollections.observableArrayList(TicketType.values()));
        }
        if (filterStatus != null) {
            filterStatus.setItems(FXCollections.observableArrayList(TicketStatus.values()));
        }

        // Load user context
        var user = LocalStorageUtil.loadCurrentUser();
        if (user.isPresent()) {
            this.currentUserId = user.get().personId();
            welcomeLabel.setText("Welcome, " + user.get().username());
            System.out.println("DEBUG: AttendeeDashboard initialized for User ID: " + currentUserId);
        } else {
            System.err.println("DEBUG: No logged-in user found in LocalStorage!");
            welcomeLabel.setText("Welcome, Guest");
        }

        // Default view state
        if (eventsView != null)
            eventsView.setVisible(true);
        if (sessionsView != null)
            sessionsView.setVisible(false);

        // Initial View State
        if (eventsView != null)
            eventsView.setVisible(true);
        if (sessionsView != null)
            sessionsView.setVisible(false);

        // ADDED: Load data on initialization
        loadData();

    }

    private void loadData() {
        if (attendeeController == null) {
            System.err.println("DEBUG: AttendeeController is null, cannot load data.");
            return;
        }
        if (currentUserId == 0) {
            System.err.println("DEBUG: currentUserId is 0, cannot load specific data.");
            return;
        }

        // Load Events
        try {
            eventsTable.setItems(FXCollections.observableArrayList(attendeeController.getAllEvents()));
        } catch (Exception e) {
            System.err.println("DEBUG: Error loading events: " + e.getMessage());
        }

        // Load Tickets
        handleFilterTickets();
    }

    @FXML
    private void handleFilterTickets() {
        if (attendeeController == null || currentUserId == 0)
            return;

        TicketType type = (filterType != null) ? filterType.getValue() : null;
        TicketStatus status = (filterStatus != null) ? filterStatus.getValue() : null;
        LocalDate date = (filterDate != null) ? filterDate.getValue() : null;

        System.out.println("DEBUG: Fetching tickets for User " + currentUserId);
        List<TicketViewModel> filtered = attendeeController.getMyTickets(currentUserId, type, status, date);
        System.out.println("DEBUG: Found " + filtered.size() + " tickets.");

        ticketsTable.setItems(FXCollections.observableArrayList(filtered));
        ticketsTable.refresh();
    }

    @FXML
    private void handleClearFilters() {
        if (filterType != null)
            filterType.setValue(null);
        if (filterStatus != null)
            filterStatus.setValue(null);
        if (filterDate != null)
            filterDate.setValue(null);
        handleFilterTickets();
    }

    @FXML
    private void handleViewSessions() {
        EventViewModel selectedEvent = eventsTable.getSelectionModel().getSelectedItem();
        if (selectedEvent == null) {
            showAlert(Alert.AlertType.WARNING, "No Event Selected", "Please select an event to view sessions.");
            return;
        }

        eventsView.setVisible(false);
        sessionsView.setVisible(true);

        if (selectedEventLabel != null) {
            selectedEventLabel.setText("Sessions for: " + selectedEvent.getName());
        }

        sessionsTable.setItems(FXCollections.observableArrayList(
                attendeeController.getSessionsForEvent(selectedEvent.getId())));
    }

    @FXML
    private void handleBackToEvents() {
        sessionsView.setVisible(false);
        eventsView.setVisible(true);
        sessionsTable.getItems().clear();
    }

    @FXML
    private void handleRegister() {
        SessionViewModel selected = sessionsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a session to register.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Register for " + selected.getTitle() + "?",
                ButtonType.YES, ButtonType.NO);
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.YES) {
                try {
                    attendeeController.registerForSession(currentUserId, selected.getId());
                    showAlert(Alert.AlertType.INFORMATION, "Success", "Registration successful!");
                    loadData(); // Refresh data
                } catch (Exception e) {
                    showAlert(Alert.AlertType.ERROR, "Registration Failed", e.getMessage());
                }
            }
        });
    }

    @FXML
    private void handleCancelRegistration() {
        TicketViewModel selected = ticketsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a ticket to cancel.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to cancel this ticket?",
                ButtonType.YES, ButtonType.NO);
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.YES) {
                try {
                    attendeeController.cancelRegistration(selected.getId());
                    showAlert(Alert.AlertType.INFORMATION, "Success", "Ticket cancelled successfully!");
                    loadData(); // Refresh data
                } catch (Exception e) {
                    showAlert(Alert.AlertType.ERROR, "Cancellation Failed", e.getMessage());
                }
            }
        });
    }

    @FXML
    private void handleRefresh() {
        loadData();
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}