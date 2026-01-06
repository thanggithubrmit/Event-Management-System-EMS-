package com.group3.ems.view_controllers;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.group3.ems.controllers.AttendeeController;
import com.group3.ems.models.Event;
import com.group3.ems.models.Person;
import com.group3.ems.models.Session;
import com.group3.ems.models.Ticket;
import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.models.enums.TicketType;
import com.group3.ems.utils.LocalStorageUtil;
import com.group3.ems.utils.PriceFormatter;
import com.group3.ems.view_models.EventViewModel;
import com.group3.ems.view_models.SessionViewModel;
import com.group3.ems.view_models.TicketViewModel;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TableCell;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author group3
 */
public class AttendeeDashboardController {

    private static final Logger LOGGER = LoggerFactory.getLogger(AttendeeDashboardController.class);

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

    // --- EVENTS SEARCH ---
    @FXML
    private TextField searchEventField;
    @FXML
    private DatePicker searchEventDate;

    // --- DATA LISTS for Filtering ---
    private ObservableList<EventViewModel> masterEventData = FXCollections.observableArrayList();
    private FilteredList<EventViewModel> filteredEventData;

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
    private TableColumn<TicketViewModel, String> colTicketType;
    @FXML
    private TableColumn<TicketViewModel, String> colTicketSession;
    @FXML
    private TableColumn<TicketViewModel, String> colTicketStatus;
    @FXML
    private TableColumn<TicketViewModel, Number> colTicketPrice;
    @FXML
    private TableColumn<TicketViewModel, LocalDate> colTicketTime;

    // History Table
    @FXML
    private TableView<SessionViewModel> historyTable;
    @FXML
    private TableColumn<SessionViewModel, String> colHistoryEvent;
    @FXML
    private TableColumn<SessionViewModel, String> colHistoryTitle;
    @FXML
    private TableColumn<SessionViewModel, String> colHistoryVenue;
    @FXML
    private TableColumn<SessionViewModel, LocalDate> colHistoryTime;

    private AttendeeController attendeeController;
    private long currentUserId;
    private String currentUserName;
    private String currentUserEmail;

    /**
     * Setter for Dependency Injection (called by RootViewController/AppConfig).
     */
    public void setAttendeeController(AttendeeController attendeeController) {
        this.attendeeController = attendeeController;
    }

    @FXML
    public void initialize() {

        // Initialize Navbar to update "Login/Logout" state
        if (navbarController != null) {
            navbarController.refreshUserState();
        }

        setupFilters();
        setupTables();

        // Default view state
        if (eventsView != null)
            eventsView.setVisible(true);
        if (sessionsView != null)
            sessionsView.setVisible(false);

        // --- SETUP EVENT FILTERING ---
        filteredEventData = new FilteredList<>(masterEventData, p -> true);

        if (searchEventField != null) {
            searchEventField.textProperty().addListener((observable, oldValue, newValue) -> updateEventFilter());
        }
        SortedList<EventViewModel> sortedData = new SortedList<>(filteredEventData);
        sortedData.comparatorProperty().bind(eventsTable.comparatorProperty());
        eventsTable.setItems(sortedData);

        // Load user context
        var user = LocalStorageUtil.loadCurrentUser();
        if (user.isPresent()) {
            this.currentUserId = user.get().personId();
            this.currentUserName = user.get().fullName();
            this.currentUserEmail = user.get().email();
            welcomeLabel.setText("Welcome, " + user.get().username());
            LOGGER.debug("AttendeeDashboard initialized for User ID: {}", currentUserId);
        } else {
            LOGGER.warn("No logged-in user found in LocalStorage!");
            welcomeLabel.setText("Welcome, Guest");
        }

        loadData();

    }

    private void updateEventFilter() {
        filteredEventData.setPredicate(event -> {
            String lowerCaseFilter = "";
            if (searchEventField != null && searchEventField.getText() != null) {
                lowerCaseFilter = searchEventField.getText().toLowerCase();
            }

            boolean matchesSearch = true;
            if (!lowerCaseFilter.isEmpty()) {
                boolean nameMatch = event.getName().toLowerCase().contains(lowerCaseFilter);
                boolean locMatch = event.getLocation().toLowerCase().contains(lowerCaseFilter);
                matchesSearch = nameMatch || locMatch;
            }

            return matchesSearch;
        });
    }

    private void loadData() {
        if (attendeeController == null || currentUserId == 0)
            return;

        // 1. Load Events
        loadEventsAsync();

        // 2. Load Tickets
        handleFilterTickets();

        // 3. Load History
        loadHistoryAsync();
    }

    private void setupTables() {
        // Events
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
        colTicketType.setCellValueFactory(new PropertyValueFactory<>("type"));
        colTicketStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colTicketPrice.setCellValueFactory(new PropertyValueFactory<>("price"));
        if (colTicketPrice != null) {
            colTicketPrice.setCellFactory(col -> new TableCell<>() {
                @Override
                protected void updateItem(Number item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                    } else {
                        BigDecimal bd = (item instanceof BigDecimal) ? (BigDecimal) item : new BigDecimal(item.toString());
                        setText(PriceFormatter.format(bd));
                    }
                }
            });
        }
        colTicketTime.setCellValueFactory(new PropertyValueFactory<>("sessionTimeRange"));

        // History (Reusing SessionViewModel logic)
        colHistoryEvent.setCellValueFactory(new PropertyValueFactory<>("eventName"));
        colHistoryTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        colHistoryVenue.setCellValueFactory(new PropertyValueFactory<>("venue"));
        colHistoryTime.setCellValueFactory(new PropertyValueFactory<>("timeRangeText"));
    }

    // --- Setup Filters ---
    private void setupFilters() {
        if (filterType != null)
            filterType.setItems(FXCollections.observableArrayList(TicketType.values()));
        if (filterStatus != null)
            filterStatus.setItems(FXCollections.observableArrayList(TicketStatus.values()));
    }

    private void loadEventsAsync() {
        if (eventsTable != null)
            eventsTable.setPlaceholder(new Label("Loading events..."));

        Task<List<EventViewModel>> task = new Task<>() {
            @Override
            protected List<EventViewModel> call() {
                return attendeeController.getAllEvents();
            }
        };

        task.setOnSucceeded(e -> {
            masterEventData.setAll(task.getValue());
            updateEventFilter();
            if (eventsTable != null && task.getValue().isEmpty()) {
                eventsTable.setPlaceholder(new Label("No events available."));
            }
        });

        task.setOnFailed(e -> {
            LOGGER.error("Failed to load events", task.getException());
            if (eventsTable != null)
                eventsTable.setPlaceholder(new Label("Error loading events."));
        });

        new Thread(task).start();
    }

    private void loadHistoryAsync() {
        if (historyTable != null)
            historyTable.setPlaceholder(new Label("Loading history..."));

        Task<List<SessionViewModel>> task = new Task<>() {
            @Override
            protected List<SessionViewModel> call() {
                return attendeeController.getPastSessions(currentUserId);
            }
        };

        task.setOnSucceeded(e -> {
            if (historyTable != null) {
                historyTable.setItems(FXCollections.observableArrayList(task.getValue()));
                if (task.getValue().isEmpty()) {
                    historyTable.setPlaceholder(new Label("No history found."));
                }
            }
        });

        task.setOnFailed(e -> {
            LOGGER.error("Failed to load history", task.getException());
            if (historyTable != null)
                historyTable.setPlaceholder(new Label("Error loading history."));
        });

        new Thread(task).start();
    }

    @FXML
    private void handleFilterTickets() {
        if (attendeeController == null || currentUserId == 0)
            return;

        TicketType type = (filterType != null) ? filterType.getValue() : null;
        TicketStatus status = (filterStatus != null) ? filterStatus.getValue() : null;
        LocalDate date = (filterDate != null) ? filterDate.getValue() : null;

        ticketsTable.setItems(FXCollections.observableArrayList());
        ticketsTable.setPlaceholder(new Label("Loading tickets..."));

        Task<List<TicketViewModel>> task = new Task<>() {
            @Override
            protected List<TicketViewModel> call() {
                LOGGER.debug("Fetching tickets for User {}", currentUserId);
                return attendeeController.getMyTickets(currentUserId, type, status, date);
            }
        };

        task.setOnSucceeded(e -> {
            List<TicketViewModel> filtered = task.getValue();
            LOGGER.debug("Found {} tickets", filtered.size());

            ticketsTable.setItems(FXCollections.observableArrayList(filtered));
            ticketsTable.refresh();

            if (filtered.isEmpty()) {
                ticketsTable.setPlaceholder(new Label("No tickets found matching your criteria."));
            }
        });

        task.setOnFailed(e -> {
            LOGGER.error("Failed to fetch tickets", task.getException());
            ticketsTable.setPlaceholder(new Label("Error loading data."));
            showAlert(Alert.AlertType.ERROR, "Error", "Could not load tickets.");
        });

        new Thread(task).start();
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

        if (attendeeController == null) {
            showAlert(Alert.AlertType.ERROR, "Error", "Controller not available.");
            return;
        }

        Optional<Session> sessionOpt = attendeeController.getSessionById(selected.getId());
        if (sessionOpt.isEmpty()) {
            showAlert(Alert.AlertType.ERROR, "Error", "Session not found.");
            return;
        }
        Session session = sessionOpt.get();
        BigDecimal basePrice = session.getBasePrice() != null ? session.getBasePrice() : BigDecimal.ZERO;

        // Registration confirmation dialog (shows base price + calculated final price before registering)
        Dialog<TicketType> dialog = new Dialog<>();
        dialog.setTitle("Confirm Registration");
        dialog.setHeaderText("Register for: " + selected.getTitle());
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);

        Label basePriceLabel = new Label("Base Price: " + PriceFormatter.format(basePrice));
        ComboBox<TicketType> typeCombo = new ComboBox<>(FXCollections.observableArrayList(TicketType.values()));
        typeCombo.getSelectionModel().select(TicketType.STANDARD);
        Label finalPriceLabel = new Label();
        finalPriceLabel.setText("Final Price: " + PriceFormatter.format(attendeeController.previewTicketPrice(session.getId(), TicketType.STANDARD)));

        typeCombo.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            TicketType tt = n != null ? n : TicketType.STANDARD;
            BigDecimal finalPrice = attendeeController.previewTicketPrice(session.getId(), tt);
            finalPriceLabel.setText("Final Price: " + PriceFormatter.format(finalPrice));
        });

        grid.addRow(0, new Label("Base price (STANDARD):"), basePriceLabel);
        grid.addRow(1, new Label("Ticket Type:"), typeCombo);
        grid.addRow(2, new Label("Calculated price:"), finalPriceLabel);
        grid.addRow(3, new Label("Note:"), new Label("No payment is processed. Ticket price is locked at creation."));

        dialog.getDialogPane().setContent(grid);

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
            if (typeCombo.getSelectionModel().getSelectedItem() == null) {
                new Alert(Alert.AlertType.WARNING, "Please select a ticket type.").showAndWait();
                evt.consume();
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            return typeCombo.getSelectionModel().getSelectedItem();
        });

        dialog.showAndWait().ifPresent(selectedType -> {
            try {
                attendeeController.registerForSession(currentUserId, session.getId(), selectedType);
                showAlert(Alert.AlertType.INFORMATION, "Success", "Registration successful!");
                loadData();
            } catch (Exception e) {
                showAlert(Alert.AlertType.ERROR, "Registration Failed", e.getMessage());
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
                    loadData();
                } catch (Exception e) {
                    showAlert(Alert.AlertType.ERROR, "Cancellation Failed", e.getMessage());
                }
            }
        });
    }

    @FXML
    private void handleViewTicket() {
        TicketViewModel selected = ticketsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a ticket to view.");
            return;
        }

        try {
            Optional<Ticket> ticketOpt = attendeeController.getTicketById(selected.getId());
            if (ticketOpt.isEmpty()) {
                showAlert(Alert.AlertType.ERROR, "Error", "Ticket data not found.");
                return;
            }
            Ticket ticket = ticketOpt.get();

            Optional<Session> sessionOpt = attendeeController.getSessionById(ticket.getSessionId());
            if (sessionOpt.isEmpty())
                return;
            Session session = sessionOpt.get();

            Optional<Event> eventOpt = attendeeController.getEventById(session.getEventId());
            if (eventOpt.isEmpty())
                return;
            Event event = eventOpt.get();

            Person person = new Person();
            person.setFullName(currentUserName != null ? currentUserName : "Attendee");
            person.setEmail(currentUserEmail != null ? currentUserEmail : "email@example.com");
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/ticket_view.fxml"));
            Parent root = loader.load();

            TicketViewController controller = loader.getController();
            controller.setTicketData(ticket, event, session, person);

            Stage stage = new Stage();
            stage.setTitle("Ticket #" + ticket.getId());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.showAndWait();

        } catch (IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Could not load ticket view: " + e.getMessage());
        }
    }
    // --- NEW: Export Logic using CsvExportUtil ---

    @FXML
    private void handleExportTickets() {
        if (ticketsTable.getItems().isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "No Data", "No tickets to export.");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Tickets CSV");
        fileChooser.setInitialFileName("my_tickets.csv");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File file = fileChooser.showSaveDialog(ticketsTable.getScene().getWindow());

        if (file != null) {
            try {
                List<String[]> data = new ArrayList<>();
                data.add(new String[] { "Ticket Code", "Session", "Type", "Status", "Price" });

                for (TicketViewModel t : ticketsTable.getItems()) {
                    data.add(new String[] {
                            t.getTicketCode(),
                            t.getSessionTitle(),
                            t.getType().toString(),
                            t.getStatus().toString(),
                            t.getPrice().toString()
                    });
                }

                attendeeController.exportTicketsToCsv(file.toPath(), data, currentUserId);
                showAlert(Alert.AlertType.INFORMATION, "Success", "Tickets exported successfully!");
            } catch (Exception e) {
                e.printStackTrace();
                showAlert(Alert.AlertType.ERROR, "Export Failed", "Could not save file: " + e.getMessage());
            }
        }
    }

    @FXML
    private void handleExportHistory() {
        if (historyTable.getItems().isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "No Data", "No history to export.");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save History CSV");
        fileChooser.setInitialFileName("my_event_history.csv");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File file = fileChooser.showSaveDialog(historyTable.getScene().getWindow());

        if (file != null) {
            try {
                List<String[]> data = new ArrayList<>();
                data.add(new String[] { "Event", "Session Title", "Venue", "Time" }); // Header

                for (SessionViewModel s : historyTable.getItems()) {
                    data.add(new String[] {
                            s.getEventName(),
                            s.getTitle(),
                            s.getVenue(),
                            s.getTimeRangeText()
                    });
                }

                attendeeController.exportScheduleToCsv(file.toPath(), data, currentUserId);
                showAlert(Alert.AlertType.INFORMATION, "Success", "History exported successfully!");
            } catch (Exception e) {
                e.printStackTrace();
                showAlert(Alert.AlertType.ERROR, "Export Failed", "Could not save file: " + e.getMessage());
            }
        }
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