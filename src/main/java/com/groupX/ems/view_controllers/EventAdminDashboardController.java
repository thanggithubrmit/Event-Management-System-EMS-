package com.groupX.ems.view_controllers;

/**
 * @author 13
 */

import com.groupX.ems.controllers.EventAdminController;
import com.groupX.ems.models.Event;
import com.groupX.ems.models.Person;
import com.groupX.ems.models.Session;
import com.groupX.ems.models.Ticket;
import com.groupX.ems.models.enums.EventStatus;
import com.groupX.ems.models.enums.EventType;
import com.groupX.ems.models.enums.Role;
import com.groupX.ems.models.enums.TicketStatus;
import com.groupX.ems.utils.CsvExportUtil;
import com.groupX.ems.utils.LocalStorageUtil;
import com.groupX.ems.view_models.EventViewModel;
import com.groupX.ems.view_models.ReportRowViewModel;
import com.groupX.ems.view_models.SessionViewModel;
import com.groupX.ems.view_models.TicketViewModel;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class EventAdminDashboardController {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML
    private Label currentRoleLabel;

    // Overview
    @FXML private Label totalEventsLabel;
    @FXML private Label activeSessionsLabel;
    @FXML private Label totalRegistrationsLabel;
    @FXML private Label upcomingEventsLabel;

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
    @FXML private TableView<SessionViewModel> sessionsTableView;
    @FXML private TableColumn<SessionViewModel, String> sessionTitleCol;
    @FXML private TableColumn<SessionViewModel, String> sessionDateTimeCol;
    @FXML private TableColumn<SessionViewModel, String> sessionPresentersCol;
    @FXML private TableColumn<SessionViewModel, String> sessionCapacityCol;
    @FXML private TableColumn<SessionViewModel, String> sessionRegisteredCol;
    @FXML private TableColumn<SessionViewModel, String> sessionAvailableCol;

    // Tickets tab
    @FXML private ComboBox<EventViewModel> eventFilterForTicketsComboBox;
    @FXML private ComboBox<TicketStatus> ticketStatusFilterComboBox;
    @FXML private DatePicker ticketDateFromPicker;
    @FXML private DatePicker ticketDateToPicker;
    @FXML private TableView<TicketViewModel> ticketsTableView;
    @FXML private TableColumn<TicketViewModel, String> ticketIdCol;
    @FXML private TableColumn<TicketViewModel, String> ticketAttendeeCol;
    @FXML private TableColumn<TicketViewModel, String> ticketEventCol;
    @FXML private TableColumn<TicketViewModel, String> ticketSessionCol;
    @FXML private TableColumn<TicketViewModel, String> ticketStatusCol;
    @FXML private TableColumn<TicketViewModel, String> ticketRegistrationDateCol;

    // Reports tab
    @FXML private ComboBox<String> reportTypeComboBox;
    @FXML private ComboBox<EventViewModel> eventFilterForReportsComboBox;
    @FXML private DatePicker reportDateFromPicker;
    @FXML private DatePicker reportDateToPicker;
    @FXML private TableView<ReportRowViewModel> reportTableView;
    @FXML private TableColumn<ReportRowViewModel, String> reportCol1;
    @FXML private TableColumn<ReportRowViewModel, String> reportCol2;
    @FXML private TableColumn<ReportRowViewModel, String> reportCol3;

    private final RootViewController root;
    private final EventAdminController controller;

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

        initTables();
        initCombos();

        eventForSessionsComboBox.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> loadSessionsForSelectedEvent());

        loadOverviewMetrics();
        loadEventsForAdmin(eventTypeFilterComboBox.getValue(), eventStatusFilterComboBox.getValue(), null);
        refreshEventCombos();
    }

    private void initCombos() {
        eventTypeFilterComboBox.setItems(FXCollections.observableArrayList(EventType.values()));
        eventStatusFilterComboBox.setItems(FXCollections.observableArrayList(EventStatus.values()));

        ticketStatusFilterComboBox.setItems(FXCollections.observableArrayList(TicketStatus.values()));

        reportTypeComboBox.setItems(FXCollections.observableArrayList(
                "Event Attendance",
                "Session Occupancy",
                "Ticket Usage"
        ));
        reportTypeComboBox.getSelectionModel().selectFirst();

        // Display event name in event ComboBoxes (instead of EventViewModel@xxxx)
        StringConverter<EventViewModel> eventConverter = new StringConverter<>() {
            @Override
            public String toString(EventViewModel object) {
                return object != null ? object.getName() : "";
            }

            @Override
            public EventViewModel fromString(String string) {
                return null;
            }
        };
        configureEventCombo(eventForSessionsComboBox, eventConverter);
        configureEventCombo(eventFilterForTicketsComboBox, eventConverter);
        configureEventCombo(eventFilterForReportsComboBox, eventConverter);
    }

    private void configureEventCombo(ComboBox<EventViewModel> combo, StringConverter<EventViewModel> converter) {
        if (combo == null) return;
        combo.setConverter(converter);
        combo.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(EventViewModel item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : converter.toString(item));
            }
        });
        combo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(EventViewModel item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : converter.toString(item));
            }
        });
    }

    private void initTables() {
        eventNameCol.setCellValueFactory(c -> c.getValue().nameProperty());
        eventTypeCol.setCellValueFactory(c -> c.getValue().eventTypeProperty());
        eventStartCol.setCellValueFactory(c -> c.getValue().startDateTextProperty());
        eventEndCol.setCellValueFactory(c -> c.getValue().endDateTextProperty());
        eventStatusCol.setCellValueFactory(c -> c.getValue().statusTextProperty());
        eventLocationCol.setCellValueFactory(c -> c.getValue().locationProperty());

        sessionTitleCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        sessionDateTimeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTimeRangeText()));
        sessionPresentersCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPresenterNames()));
        sessionCapacityCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getCapacity())));
        sessionRegisteredCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getRegistered())));
        sessionAvailableCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getAvailable())));

        ticketIdCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getId())));
        ticketAttendeeCol.setCellValueFactory(c -> new SimpleStringProperty(safe(c.getValue().getAttendeeName())));
        ticketEventCol.setCellValueFactory(c -> new SimpleStringProperty(safe(c.getValue().getEventName())));
        ticketSessionCol.setCellValueFactory(c -> new SimpleStringProperty(safe(c.getValue().getSessionTitle())));
        ticketStatusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus() != null ? c.getValue().getStatus().name() : ""));
        ticketRegistrationDateCol.setCellValueFactory(c -> new SimpleStringProperty(safe(c.getValue().getRegistrationDate())));

        reportCol1.setCellValueFactory(c -> c.getValue().column1Property());
        reportCol2.setCellValueFactory(c -> c.getValue().column2Property());
        reportCol3.setCellValueFactory(c -> c.getValue().column3Property());
    }

    private void loadOverviewMetrics() {
        EventAdminController.OverviewMetrics m = controller.getOverviewMetrics();
        totalEventsLabel.setText(String.valueOf(m.totalEvents()));
        activeSessionsLabel.setText(String.valueOf(m.activeSessions()));
        totalRegistrationsLabel.setText(String.valueOf(m.totalRegistrations()));
        upcomingEventsLabel.setText(String.valueOf(m.upcomingEvents()));
    }

    private void refreshEventCombos() {
        List<EventViewModel> events = eventsTableView.getItems();
        eventForSessionsComboBox.setItems(FXCollections.observableArrayList(events));
        eventFilterForTicketsComboBox.setItems(FXCollections.observableArrayList(events));
        eventFilterForReportsComboBox.setItems(FXCollections.observableArrayList(events));
    }

    // ===== Overview actions =====
    @FXML
    private void onCreateEventClicked() {
        onAddEventClicked();
    }

    @FXML
    private void onManageSessionsClicked() {
        // Simple: select Sessions tab (index 2)
        // TabPane is in FXML but we can just rely on user; keep stub.
    }

    @FXML
    private void onOpenReportsClicked() {
        // Stub
    }

    // ===== Events tab actions =====
    @FXML
    private void onClearEventFiltersClicked() {
        eventTypeFilterComboBox.getSelectionModel().clearSelection();
        eventStatusFilterComboBox.getSelectionModel().clearSelection();
        if (eventSearchField != null) {
            eventSearchField.clear();
        }
        loadEventsForAdmin(null, null, null);
    }

    private void loadEventsForAdmin(EventType type, EventStatus status) {
        loadEventsForAdmin(type, status, eventSearchField != null ? eventSearchField.getText() : null);
    }

    private void loadEventsForAdmin(EventType type, EventStatus status, String searchText) {
        List<EventViewModel> rows = controller.findEventsForAdmin(type, status, searchText).stream()
                .map(EventViewModel::fromEvent)
                .toList();
        eventsTableView.setItems(FXCollections.observableArrayList(rows));
        refreshEventCombos();
    }

    @FXML
    private void onSearchEventsClicked() {
        loadEventsForAdmin(eventTypeFilterComboBox.getValue(), eventStatusFilterComboBox.getValue(),
                eventSearchField != null ? eventSearchField.getText() : null);
    }

    @FXML
    private void onAddEventClicked() {
        EventEditDialog dialog = new EventEditDialog(null);
        Optional<Event> result = dialog.showAndWait();
        result.ifPresent(e -> {
            controller.createEvent(e);
            loadEventsForAdmin(eventTypeFilterComboBox.getValue(), eventStatusFilterComboBox.getValue(),
                    eventSearchField != null ? eventSearchField.getText() : null);
            loadOverviewMetrics();
        });
    }

    @FXML
    private void onEditEventClicked() {
        EventViewModel selected = eventsTableView.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        EventEditDialog dialog = new EventEditDialog(selected);
        dialog.showAndWait().ifPresent(e -> {
            e.setId(selected.getId());
            controller.updateEvent(e);
            loadEventsForAdmin(eventTypeFilterComboBox.getValue(), eventStatusFilterComboBox.getValue(),
                    eventSearchField != null ? eventSearchField.getText() : null);
        });
    }

    @FXML
    private void onDeleteEventClicked() {
        EventViewModel selected = eventsTableView.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        controller.deleteEvents(List.of(selected.getId()));
        loadEventsForAdmin(eventTypeFilterComboBox.getValue(), eventStatusFilterComboBox.getValue(),
                eventSearchField != null ? eventSearchField.getText() : null);
        loadOverviewMetrics();
    }

    // ===== Sessions tab actions =====
    @FXML
    private void onAddSessionClicked() {
        EventViewModel ev = eventForSessionsComboBox.getSelectionModel().getSelectedItem();
        if (ev == null) return;
        SessionEditDialog dialog = new SessionEditDialog(null);
        dialog.showAndWait().ifPresent(s -> {
            controller.createSession(s, ev.getId());
            loadSessionsForSelectedEvent();
            loadOverviewMetrics();
        });
    }

    @FXML
    private void onEditSessionClicked() {
        EventViewModel ev = eventForSessionsComboBox.getSelectionModel().getSelectedItem();
        SessionViewModel sel = sessionsTableView.getSelectionModel().getSelectedItem();
        if (ev == null || sel == null) return;
        SessionEditDialog dialog = new SessionEditDialog(sel);
        dialog.showAndWait().ifPresent(s -> {
            s.setId(sel.getId());
            s.setEventId(ev.getId());
            controller.updateSession(s);
            loadSessionsForSelectedEvent();
        });
    }

    @FXML
    private void onDeleteSessionClicked() {
        SessionViewModel sel = sessionsTableView.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        controller.deleteSessions(List.of(sel.getId()));
        loadSessionsForSelectedEvent();
        loadOverviewMetrics();
    }

    @FXML
    private void onAssignPresenterClicked() {
        SessionViewModel sel = sessionsTableView.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Assign Presenter");
        dialog.setHeaderText("Enter presenter person_id:");
        dialog.showAndWait().ifPresent(text -> {
            try {
                long presenterId = Long.parseLong(text.trim());
                controller.assignPresenterToSession(sel.getId(), presenterId);
            } catch (Exception ignored) {
            }
        });
    }

    @FXML
    private void loadSessionsForSelectedEvent() {
        EventViewModel ev = eventForSessionsComboBox.getSelectionModel().getSelectedItem();
        if (ev == null) {
            sessionsTableView.setItems(FXCollections.observableArrayList());
            return;
        }
        List<Session> sessions = controller.findSessionsForEvent(ev.getId());
        var registeredMap = controller.countRegisteredBySessionIds(sessions.stream().map(Session::getId).toList());
        List<SessionViewModel> vms = sessions.stream().map(s -> {
            int reg = registeredMap.getOrDefault(s.getId(), 0);
            int avail = Math.max(0, s.getCapacity() - reg);
            String dt = (s.getStartTime() != null ? DT.format(s.getStartTime()) : "") + " - " + (s.getEndTime() != null ? DT.format(s.getEndTime()) : "");
            SessionViewModel vm = new SessionViewModel(s.getId(), s.getTitle(), dt, "", s.getCapacity(), reg, avail);
            vm.setVenue(s.getVenue());
            return vm;
        }).toList();
        sessionsTableView.setItems(FXCollections.observableArrayList(vms));
    }

    // ===== Tickets tab actions =====
    @FXML
    private void onClearTicketFiltersClicked() {
        eventFilterForTicketsComboBox.getSelectionModel().clearSelection();
        ticketStatusFilterComboBox.getSelectionModel().clearSelection();
        ticketDateFromPicker.setValue(null);
        ticketDateToPicker.setValue(null);
        ticketsTableView.setItems(FXCollections.observableArrayList());
    }

    @FXML
    private void onLoadTicketsClicked() {
        EventViewModel ev = eventFilterForTicketsComboBox.getSelectionModel().getSelectedItem();
        Long eventId = ev != null ? ev.getId() : null;
        TicketStatus st = ticketStatusFilterComboBox.getSelectionModel().getSelectedItem();

        List<Ticket> tickets = controller.findTicketsForAdmin(eventId, st, ticketDateFromPicker.getValue(), ticketDateToPicker.getValue());
        List<TicketViewModel> vms = new ArrayList<>();
        for (Ticket t : tickets) {
            String attendee = controller.findPerson(t.getAttendeeId()).map(Person::getFullName).orElse("Attendee #" + t.getAttendeeId());
            Session session = controller.findSession(t.getSessionId()).orElse(null);
            String sessionTitle = session != null ? session.getTitle() : ("Session #" + t.getSessionId());
            String eventName = "";
            if (session != null) {
                eventName = controller.findEvent(session.getEventId()).map(Event::getName).orElse("Event #" + session.getEventId());
            } else if (ev != null) {
                eventName = ev.getName();
            }
            String regDate = (t.getQrCode() != null && t.getQrCode().getCreatedAt() != null) ? t.getQrCode().getCreatedAt().toString() : "";
            TicketViewModel vm = new TicketViewModel(t.getId(), attendee, eventName, sessionTitle, t.getStatus(), regDate);
            vms.add(vm);
        }
        ticketsTableView.setItems(FXCollections.observableArrayList(vms));
    }

    @FXML
    private void onUpdateTicketStatusClicked() {
        TicketViewModel selected = ticketsTableView.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        ChoiceDialog<TicketStatus> dialog = new ChoiceDialog<>(selected.getStatus(), TicketStatus.values());
        dialog.setTitle("Update Ticket Status");
        dialog.setHeaderText("Select new status");
        dialog.showAndWait().ifPresent(newStatus -> {
            controller.updateTicketStatus(selected.getId(), newStatus);
            onLoadTicketsClicked();
            loadOverviewMetrics();
        });
    }

    // ===== Reports tab actions =====
    @FXML
    private void onGenerateReportClicked() {
        String type = reportTypeComboBox.getSelectionModel().getSelectedItem();
        EventViewModel ev = eventFilterForReportsComboBox.getSelectionModel().getSelectedItem();
        Long eventId = ev != null ? ev.getId() : null;
        List<EventAdminController.ReportRow> rows = controller.generateReport(type, eventId, reportDateFromPicker.getValue(), reportDateToPicker.getValue());
        reportTableView.setItems(FXCollections.observableArrayList(
                rows.stream().map(r -> new ReportRowViewModel(r.column1(), r.column2(), r.column3())).toList()
        ));
    }

    @FXML
    private void onExportCsvClicked() {
        if (reportTableView.getItems() == null || reportTableView.getItems().isEmpty()) {
            new Alert(Alert.AlertType.INFORMATION, "No report rows to export.").showAndWait();
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export report to CSV");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        java.io.File file = chooser.showSaveDialog(reportTableView.getScene().getWindow());
        if (file == null) return;
        try {
            List<String[]> data = new ArrayList<>();
            data.add(new String[]{"Column 1", "Column 2", "Column 3"});
            for (ReportRowViewModel r : reportTableView.getItems()) {
                data.add(new String[]{r.getColumn1(), r.getColumn2(), r.getColumn3()});
            }
            CsvExportUtil.writeCsv(Path.of(file.toURI()), data);
            new Alert(Alert.AlertType.INFORMATION, "Exported successfully.").showAndWait();
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Export failed: " + e.getMessage()).showAndWait();
        }
    }

    private String safe(String v) {
        return v == null ? "" : v;
    }

    // ===== Simple dialogs (stubby but functional) =====
    private static class EventEditDialog extends Dialog<Event> {
        private final TextField name = new TextField();
        private final ComboBox<EventType> type = new ComboBox<>(FXCollections.observableArrayList(EventType.values()));
        private final DatePicker start = new DatePicker();
        private final DatePicker end = new DatePicker();
        private final ComboBox<EventStatus> status = new ComboBox<>(FXCollections.observableArrayList(EventStatus.values()));
        private final TextField location = new TextField();

        EventEditDialog(EventViewModel existing) {
            setTitle(existing == null ? "Create Event" : "Edit Event");
            getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

            GridPane grid = new GridPane();
            grid.setHgap(10);
            grid.setVgap(10);
            grid.addRow(0, new Label("Name"), name);
            grid.addRow(1, new Label("Type"), type);
            grid.addRow(2, new Label("Start"), start);
            grid.addRow(3, new Label("End"), end);
            grid.addRow(4, new Label("Status"), status);
            grid.addRow(5, new Label("Location"), location);
            getDialogPane().setContent(grid);

            if (existing != null) {
                name.setText(existing.getName());
                location.setText(existing.getLocation());
            }
            type.getSelectionModel().selectFirst();
            status.getSelectionModel().select(EventStatus.SCHEDULED);

            setResultConverter(btn -> {
                if (btn != ButtonType.OK) return null;
                Event e = new Event();
                e.setName(name.getText());
                e.setType(type.getSelectionModel().getSelectedItem());
                e.setStartDate(start.getValue());
                e.setEndDate(end.getValue());
                e.setStatus(status.getSelectionModel().getSelectedItem());
                e.setLocation(location.getText());
                return e;
            });
        }
    }

    private static class SessionEditDialog extends Dialog<Session> {
        private final TextField title = new TextField();
        private final TextField venue = new TextField();
        private final TextField start = new TextField();
        private final TextField end = new TextField();
        private final TextField capacity = new TextField();

        SessionEditDialog(SessionViewModel existing) {
            setTitle(existing == null ? "Create Session" : "Edit Session");
            getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

            GridPane grid = new GridPane();
            grid.setHgap(10);
            grid.setVgap(10);
            grid.addRow(0, new Label("Title"), title);
            grid.addRow(1, new Label("Venue"), venue);
            grid.addRow(2, new Label("Start (yyyy-MM-dd HH:mm)"), start);
            grid.addRow(3, new Label("End (yyyy-MM-dd HH:mm)"), end);
            grid.addRow(4, new Label("Capacity"), capacity);
            getDialogPane().setContent(grid);

            setResultConverter(btn -> {
                if (btn != ButtonType.OK) return null;
                try {
                    Session s = new Session();
                    s.setTitle(title.getText());
                    s.setVenue(venue.getText());
                    s.setStartTime(java.time.LocalDateTime.parse(start.getText(), DT));
                    s.setEndTime(java.time.LocalDateTime.parse(end.getText(), DT));
                    s.setCapacity(Integer.parseInt(capacity.getText().trim()));
                    s.setStatus(com.groupX.ems.models.enums.SessionStatus.SCHEDULED);
                    return s;
                } catch (Exception e) {
                    return null;
                }
            });
        }
    }
}

