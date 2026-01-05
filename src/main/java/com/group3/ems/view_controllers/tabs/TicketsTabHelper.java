package com.group3.ems.view_controllers.tabs;

/**
 * @author group3
 */

import com.group3.ems.controllers.EventAdminController;
import com.group3.ems.models.Event;
import com.group3.ems.models.Person;
import com.group3.ems.models.Session;
import com.group3.ems.models.Ticket;
import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.view_controllers.dialogs.TicketGenDialog;
import com.group3.ems.view_models.EventViewModel;
import com.group3.ems.view_models.SessionViewModel;
import com.group3.ems.view_models.TicketViewModel;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.scene.control.Alert;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class TicketsTabHelper {

    private static final Logger LOGGER = LoggerFactory.getLogger(TicketsTabHelper.class);
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final EventAdminController controller;
    private boolean isLoaded = false;

    private final ComboBox<EventViewModel> eventFilterForTicketsComboBox;
    private final ComboBox<SessionViewModel> sessionFilterForTicketsComboBox;
    private final ComboBox<TicketStatus> ticketStatusFilterComboBox;
    private final DatePicker ticketDateFromPicker;
    private final DatePicker ticketDateToPicker;
    private final TextField ticketSearchField;
    private final TableView<TicketViewModel> ticketsTableView;
    private final TableColumn<TicketViewModel, String> ticketIdCol;
    private final TableColumn<TicketViewModel, String> ticketAttendeeCol;
    private final TableColumn<TicketViewModel, String> ticketEventCol;
    private final TableColumn<TicketViewModel, String> ticketSessionCol;
    private final TableColumn<TicketViewModel, String> ticketStatusCol;
    private final TableColumn<TicketViewModel, String> ticketRegistrationDateCol;

    private final Runnable reloadAllEventCombos;
    private final Runnable reloadOverviewMetrics;

    public TicketsTabHelper(EventAdminController controller,
                            ComboBox<EventViewModel> eventFilterForTicketsComboBox,
                            ComboBox<SessionViewModel> sessionFilterForTicketsComboBox,
                            ComboBox<TicketStatus> ticketStatusFilterComboBox,
                            DatePicker ticketDateFromPicker,
                            DatePicker ticketDateToPicker,
                            TextField ticketSearchField,
                            TableView<TicketViewModel> ticketsTableView,
                            TableColumn<TicketViewModel, String> ticketIdCol,
                            TableColumn<TicketViewModel, String> ticketAttendeeCol,
                            TableColumn<TicketViewModel, String> ticketEventCol,
                            TableColumn<TicketViewModel, String> ticketSessionCol,
                            TableColumn<TicketViewModel, String> ticketStatusCol,
                            TableColumn<TicketViewModel, String> ticketRegistrationDateCol,
                            Runnable reloadAllEventCombos,
                            Runnable reloadOverviewMetrics) {
        this.controller = Objects.requireNonNull(controller);
        this.eventFilterForTicketsComboBox = eventFilterForTicketsComboBox;
        this.sessionFilterForTicketsComboBox = sessionFilterForTicketsComboBox;
        this.ticketStatusFilterComboBox = ticketStatusFilterComboBox;
        this.ticketDateFromPicker = ticketDateFromPicker;
        this.ticketDateToPicker = ticketDateToPicker;
        this.ticketSearchField = ticketSearchField;
        this.ticketsTableView = ticketsTableView;
        this.ticketIdCol = ticketIdCol;
        this.ticketAttendeeCol = ticketAttendeeCol;
        this.ticketEventCol = ticketEventCol;
        this.ticketSessionCol = ticketSessionCol;
        this.ticketStatusCol = ticketStatusCol;
        this.ticketRegistrationDateCol = ticketRegistrationDateCol;
        this.reloadAllEventCombos = reloadAllEventCombos;
        this.reloadOverviewMetrics = reloadOverviewMetrics;
    }

    public void init() {
        if (ticketStatusFilterComboBox != null) {
            ticketStatusFilterComboBox.setItems(FXCollections.observableArrayList(TicketStatus.values()));
        }

        configureEventCombo(eventFilterForTicketsComboBox);
        configureSessionCombo(sessionFilterForTicketsComboBox);

        if (ticketIdCol != null) ticketIdCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getId())));
        if (ticketAttendeeCol != null) ticketAttendeeCol.setCellValueFactory(c -> new SimpleStringProperty(safe(c.getValue().getAttendeeName())));
        if (ticketEventCol != null) ticketEventCol.setCellValueFactory(c -> new SimpleStringProperty(safe(c.getValue().getEventName())));
        if (ticketSessionCol != null) ticketSessionCol.setCellValueFactory(c -> new SimpleStringProperty(safe(c.getValue().getSessionTitle())));
        if (ticketStatusCol != null) ticketStatusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus() != null ? c.getValue().getStatus().name() : ""));
        if (ticketRegistrationDateCol != null) ticketRegistrationDateCol.setCellValueFactory(c -> new SimpleStringProperty(safe(c.getValue().getRegistrationDate())));

        if (eventFilterForTicketsComboBox != null) {
            eventFilterForTicketsComboBox.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> refreshTicketSessionsCombo());
        }
    }

    public void onClearTicketFiltersClicked() {
        if (eventFilterForTicketsComboBox != null) eventFilterForTicketsComboBox.getSelectionModel().clearSelection();
        if (sessionFilterForTicketsComboBox != null) sessionFilterForTicketsComboBox.getSelectionModel().clearSelection();
        if (ticketStatusFilterComboBox != null) ticketStatusFilterComboBox.getSelectionModel().clearSelection();
        if (ticketDateFromPicker != null) ticketDateFromPicker.setValue(null);
        if (ticketDateToPicker != null) ticketDateToPicker.setValue(null);
        if (ticketSearchField != null) ticketSearchField.clear();
        if (ticketsTableView != null) ticketsTableView.setItems(FXCollections.observableArrayList());
    }

    public void onRefreshTicketsClicked() {
        refreshAsync();
    }

    public boolean isLoaded() {
        return isLoaded;
    }

    public void onLoadTicketsClickedAsync() {
        EventViewModel ev = eventFilterForTicketsComboBox != null ? eventFilterForTicketsComboBox.getSelectionModel().getSelectedItem() : null;
        Long eventId = ev != null ? ev.getId() : null;
        SessionViewModel sv = sessionFilterForTicketsComboBox != null ? sessionFilterForTicketsComboBox.getSelectionModel().getSelectedItem() : null;
        Long sessionId = sv != null ? sv.getId() : null;
        TicketStatus st = ticketStatusFilterComboBox != null ? ticketStatusFilterComboBox.getSelectionModel().getSelectedItem() : null;
        LocalDate from = ticketDateFromPicker != null ? ticketDateFromPicker.getValue() : null;
        LocalDate to = ticketDateToPicker != null ? ticketDateToPicker.getValue() : null;
        String q = ticketSearchField != null ? ticketSearchField.getText() : null;
        String eventNameFallback = ev != null ? ev.getName() : "";

        Task<List<TicketViewModel>> task = new Task<List<TicketViewModel>>() {
            @Override
            protected List<TicketViewModel> call() throws Exception {
                List<Ticket> tickets = controller.findTicketsForAdmin(eventId, sessionId, st, from, to, q);
                List<TicketViewModel> vms = new ArrayList<>();
                for (Ticket t : tickets) {
                    String attendee = controller.findPerson(t.getAttendeeId()).map(Person::getFullName).orElse("Attendee #" + t.getAttendeeId());
                    Session session = controller.findSession(t.getSessionId()).orElse(null);
                    String sessionTitle = session != null ? session.getTitle() : ("Session #" + t.getSessionId());
                    String eventName = "";
                    if (session != null) {
                        eventName = controller.findEvent(session.getEventId()).map(Event::getName).orElse("Event #" + session.getEventId());
                    } else if (!eventNameFallback.isEmpty()) {
                        eventName = eventNameFallback;
                    }
                    String regDate = (t.getQrCode() != null && t.getQrCode().getCreatedAt() != null) ? t.getQrCode().getCreatedAt().toString() : "";
                    TicketViewModel vm = new TicketViewModel(t.getId(), attendee, eventName, sessionTitle, t.getStatus(), regDate);
                    vms.add(vm);
                }
                return vms;
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    if (ticketsTableView != null) {
                        ticketsTableView.setItems(FXCollections.observableArrayList(getValue()));
                        isLoaded = true;
                    }
                });
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to load tickets", getException());
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR,
                        "Failed to load tickets: " + getException().getMessage()).showAndWait();
                });
            }
        };
        new Thread(task).start();
    }

    public void onLoadTicketsClicked() {
        onLoadTicketsClickedAsync();
    }

    public void refreshAsync() {
        if (reloadAllEventCombos != null) reloadAllEventCombos.run();
        refreshTicketSessionsCombo();
        onLoadTicketsClickedAsync();
    }

    public void onGenerateTicketsForSelectedEventClicked() {
        EventViewModel ev = eventFilterForTicketsComboBox != null ? eventFilterForTicketsComboBox.getSelectionModel().getSelectedItem() : null;
        if (ev == null) {
            new Alert(Alert.AlertType.INFORMATION, "Select an event first.").showAndWait();
            return;
        }
        TicketGenDialog dialog = new TicketGenDialog();
        dialog.showAndWait().ifPresent(cfg -> {
            int inserted = controller.generateTicketsForEvent(ev.getId(), cfg.type(), cfg.price());
            new Alert(Alert.AlertType.INFORMATION, "Generated " + inserted + " ticket(s) for scheduled attendees.").showAndWait();
            if (reloadOverviewMetrics != null) reloadOverviewMetrics.run();
            onLoadTicketsClickedAsync();
        });
    }

    public void onUpdateTicketStatusClicked() {
        if (ticketsTableView == null) return;
        TicketViewModel selected = ticketsTableView.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        ChoiceDialog<TicketStatus> dialog = new ChoiceDialog<>(selected.getStatus(), TicketStatus.values());
        dialog.setTitle("Update Ticket Status");
        dialog.setHeaderText("Select new status");
        dialog.showAndWait().ifPresent(newStatus -> {
            controller.updateTicketStatus(selected.getId(), newStatus);
            onLoadTicketsClickedAsync();
            if (reloadOverviewMetrics != null) reloadOverviewMetrics.run();
        });
    }

    public void refreshTicketSessionsCombo() {
        if (sessionFilterForTicketsComboBox == null || eventFilterForTicketsComboBox == null) return;
        EventViewModel ev = eventFilterForTicketsComboBox.getSelectionModel().getSelectedItem();
        if (ev == null) {
            sessionFilterForTicketsComboBox.setItems(FXCollections.observableArrayList());
            return;
        }
        List<Session> sessions = controller.findSessionsForEvent(ev.getId());
        List<SessionViewModel> vms = sessions.stream().map(s -> {
            String dt = (s.getStartTime() != null ? DT.format(s.getStartTime()) : "") + " - " + (s.getEndTime() != null ? DT.format(s.getEndTime()) : "");
            SessionViewModel vm = new SessionViewModel(s.getId(), s.getTitle(), dt, "", s.getCapacity(), 0, 0);
            vm.setVenue(s.getVenue());
            return vm;
        }).toList();
        sessionFilterForTicketsComboBox.setItems(FXCollections.observableArrayList(vms));
    }

    private void configureEventCombo(ComboBox<EventViewModel> combo) {
        if (combo == null) return;
        StringConverter<EventViewModel> converter = new StringConverter<>() {
            @Override
            public String toString(EventViewModel object) {
                return object != null ? object.getName() : "";
            }

            @Override
            public EventViewModel fromString(String string) {
                return null;
            }
        };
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

    private void configureSessionCombo(ComboBox<SessionViewModel> combo) {
        if (combo == null) return;
        combo.setConverter(new StringConverter<>() {
            @Override
            public String toString(SessionViewModel object) {
                return object != null ? object.toString() : "";
            }

            @Override
            public SessionViewModel fromString(String string) {
                return null;
            }
        });
        combo.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(SessionViewModel item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.toString());
            }
        });
        combo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(SessionViewModel item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.toString());
            }
        });
    }

    private String safe(String v) {
        return v == null ? "" : v;
    }
}


