package com.groupX.ems.view_controllers.systemadmin;

/**
 * @author 13
 */

import com.groupX.ems.controllers.SystemAdminController;
import com.groupX.ems.models.Event;
import com.groupX.ems.models.Person;
import com.groupX.ems.models.Schedule;
import com.groupX.ems.models.Session;
import com.groupX.ems.models.Ticket;
import com.groupX.ems.models.enums.Role;
import javafx.collections.FXCollections;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class SysEntitiesTabHelper {

    private final SystemAdminController controller;

    // Persons table
    private final TableView<Person> personsTableView;
    private final TableColumn<Person, Long> personIdCol;
    private final TableColumn<Person, String> personNameCol;
    private final TableColumn<Person, String> personUsernameCol;
    private final TableColumn<Person, String> personEmailCol;
    private final TableColumn<Person, String> personRoleCol;

    // Events table
    private final TableView<Event> eventsEntityTableView;
    private final TableColumn<Event, Long> eventIdCol;
    private final TableColumn<Event, String> eventNameCol;
    private final TableColumn<Event, String> eventTypeCol;
    private final TableColumn<Event, String> eventStatusCol;
    private final TableColumn<Event, String> eventStartCol;
    private final TableColumn<Event, String> eventLocationCol;

    // Sessions table
    private final TableView<Session> sessionsEntityTableView;
    private final TableColumn<Session, Long> sessionIdCol;
    private final TableColumn<Session, String> sessionTitleCol;
    private final TableColumn<Session, Long> sessionEventIdCol;
    private final TableColumn<Session, String> sessionStatusCol;
    private final TableColumn<Session, Integer> sessionCapacityCol;
    private final TableColumn<Session, String> sessionVenueCol;

    // Tickets table
    private final TableView<Ticket> ticketsEntityTableView;
    private final TableColumn<Ticket, Long> ticketIdCol;
    private final TableColumn<Ticket, Long> ticketSessionIdCol;
    private final TableColumn<Ticket, Long> ticketAttendeeIdCol;
    private final TableColumn<Ticket, String> ticketStatusCol;
    private final TableColumn<Ticket, String> ticketTypeCol;
    private final TableColumn<Ticket, String> ticketPriceCol;

    // Schedules table
    private final TableView<Schedule> schedulesTableView;
    private final TableColumn<Schedule, Long> scheduleIdCol;
    private final TableColumn<Schedule, Long> scheduleAttendeeIdCol;
    private final TableColumn<Schedule, Long> scheduleSessionIdCol;
    private final TableColumn<Schedule, String> scheduleCreatedAtCol;

    public SysEntitiesTabHelper(SystemAdminController controller,
                                TableView<Person> personsTableView,
                                TableColumn<Person, Long> personIdCol,
                                TableColumn<Person, String> personNameCol,
                                TableColumn<Person, String> personUsernameCol,
                                TableColumn<Person, String> personEmailCol,
                                TableColumn<Person, String> personRoleCol,
                                TableView<Event> eventsEntityTableView,
                                TableColumn<Event, Long> eventIdCol,
                                TableColumn<Event, String> eventNameCol,
                                TableColumn<Event, String> eventTypeCol,
                                TableColumn<Event, String> eventStatusCol,
                                TableColumn<Event, String> eventStartCol,
                                TableColumn<Event, String> eventLocationCol,
                                TableView<Session> sessionsEntityTableView,
                                TableColumn<Session, Long> sessionIdCol,
                                TableColumn<Session, String> sessionTitleCol,
                                TableColumn<Session, Long> sessionEventIdCol,
                                TableColumn<Session, String> sessionStatusCol,
                                TableColumn<Session, Integer> sessionCapacityCol,
                                TableColumn<Session, String> sessionVenueCol,
                                TableView<Ticket> ticketsEntityTableView,
                                TableColumn<Ticket, Long> ticketIdCol,
                                TableColumn<Ticket, Long> ticketSessionIdCol,
                                TableColumn<Ticket, Long> ticketAttendeeIdCol,
                                TableColumn<Ticket, String> ticketStatusCol,
                                TableColumn<Ticket, String> ticketTypeCol,
                                TableColumn<Ticket, String> ticketPriceCol,
                                TableView<Schedule> schedulesTableView,
                                TableColumn<Schedule, Long> scheduleIdCol,
                                TableColumn<Schedule, Long> scheduleAttendeeIdCol,
                                TableColumn<Schedule, Long> scheduleSessionIdCol,
                                TableColumn<Schedule, String> scheduleCreatedAtCol) {
        this.controller = Objects.requireNonNull(controller);
        this.personsTableView = personsTableView;
        this.personIdCol = personIdCol;
        this.personNameCol = personNameCol;
        this.personUsernameCol = personUsernameCol;
        this.personEmailCol = personEmailCol;
        this.personRoleCol = personRoleCol;
        this.eventsEntityTableView = eventsEntityTableView;
        this.eventIdCol = eventIdCol;
        this.eventNameCol = eventNameCol;
        this.eventTypeCol = eventTypeCol;
        this.eventStatusCol = eventStatusCol;
        this.eventStartCol = eventStartCol;
        this.eventLocationCol = eventLocationCol;
        this.sessionsEntityTableView = sessionsEntityTableView;
        this.sessionIdCol = sessionIdCol;
        this.sessionTitleCol = sessionTitleCol;
        this.sessionEventIdCol = sessionEventIdCol;
        this.sessionStatusCol = sessionStatusCol;
        this.sessionCapacityCol = sessionCapacityCol;
        this.sessionVenueCol = sessionVenueCol;
        this.ticketsEntityTableView = ticketsEntityTableView;
        this.ticketIdCol = ticketIdCol;
        this.ticketSessionIdCol = ticketSessionIdCol;
        this.ticketAttendeeIdCol = ticketAttendeeIdCol;
        this.ticketStatusCol = ticketStatusCol;
        this.ticketTypeCol = ticketTypeCol;
        this.ticketPriceCol = ticketPriceCol;
        this.schedulesTableView = schedulesTableView;
        this.scheduleIdCol = scheduleIdCol;
        this.scheduleAttendeeIdCol = scheduleAttendeeIdCol;
        this.scheduleSessionIdCol = scheduleSessionIdCol;
        this.scheduleCreatedAtCol = scheduleCreatedAtCol;
    }

    public void init() {
        setupPersonsTable();
        setupEventsTable();
        setupSessionsTable();
        setupTicketsTable();
        setupSchedulesTable();
    }

    private void setupPersonsTable() {
        if (personIdCol != null) personIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        if (personNameCol != null) personNameCol.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        if (personUsernameCol != null) personUsernameCol.setCellValueFactory(new PropertyValueFactory<>("username"));
        if (personEmailCol != null) personEmailCol.setCellValueFactory(new PropertyValueFactory<>("email"));
        if (personRoleCol != null) personRoleCol.setCellValueFactory(c -> {
            Role role = c.getValue().getRole();
            return new javafx.beans.property.SimpleStringProperty(role != null ? role.name() : "");
        });
    }

    private void setupEventsTable() {
        if (eventIdCol != null) eventIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        if (eventNameCol != null) eventNameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        if (eventTypeCol != null) eventTypeCol.setCellValueFactory(c -> {
            return new javafx.beans.property.SimpleStringProperty(
                    c.getValue().getType() != null ? c.getValue().getType().name() : "");
        });
        if (eventStatusCol != null) eventStatusCol.setCellValueFactory(c -> {
            return new javafx.beans.property.SimpleStringProperty(
                    c.getValue().getStatus() != null ? c.getValue().getStatus().name() : "");
        });
        if (eventStartCol != null) eventStartCol.setCellValueFactory(c -> {
            return new javafx.beans.property.SimpleStringProperty(
                    c.getValue().getStartDate() != null ? c.getValue().getStartDate().toString() : "");
        });
        if (eventLocationCol != null) eventLocationCol.setCellValueFactory(new PropertyValueFactory<>("location"));
    }

    private void setupSessionsTable() {
        if (sessionIdCol != null) sessionIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        if (sessionTitleCol != null) sessionTitleCol.setCellValueFactory(new PropertyValueFactory<>("title"));
        if (sessionEventIdCol != null) sessionEventIdCol.setCellValueFactory(new PropertyValueFactory<>("eventId"));
        if (sessionStatusCol != null) sessionStatusCol.setCellValueFactory(c -> {
            return new javafx.beans.property.SimpleStringProperty(
                    c.getValue().getStatus() != null ? c.getValue().getStatus().name() : "");
        });
        if (sessionCapacityCol != null) sessionCapacityCol.setCellValueFactory(new PropertyValueFactory<>("capacity"));
        if (sessionVenueCol != null) sessionVenueCol.setCellValueFactory(new PropertyValueFactory<>("venue"));
    }

    private void setupTicketsTable() {
        if (ticketIdCol != null) ticketIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        if (ticketSessionIdCol != null) ticketSessionIdCol.setCellValueFactory(new PropertyValueFactory<>("sessionId"));
        if (ticketAttendeeIdCol != null) ticketAttendeeIdCol.setCellValueFactory(new PropertyValueFactory<>("attendeeId"));
        if (ticketStatusCol != null) ticketStatusCol.setCellValueFactory(c -> {
            return new javafx.beans.property.SimpleStringProperty(
                    c.getValue().getStatus() != null ? c.getValue().getStatus().name() : "");
        });
        if (ticketTypeCol != null) ticketTypeCol.setCellValueFactory(c -> {
            return new javafx.beans.property.SimpleStringProperty(
                    c.getValue().getType() != null ? c.getValue().getType().name() : "");
        });
        if (ticketPriceCol != null) ticketPriceCol.setCellValueFactory(c -> {
            return new javafx.beans.property.SimpleStringProperty(
                    c.getValue().getPrice() != null ? c.getValue().getPrice().toString() : "");
        });
    }

    private void setupSchedulesTable() {
        if (scheduleIdCol != null) scheduleIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        if (scheduleAttendeeIdCol != null) scheduleAttendeeIdCol.setCellValueFactory(new PropertyValueFactory<>("attendeeId"));
        if (scheduleSessionIdCol != null) scheduleSessionIdCol.setCellValueFactory(new PropertyValueFactory<>("sessionId"));
        if (scheduleCreatedAtCol != null) scheduleCreatedAtCol.setCellValueFactory(c -> {
            LocalDateTime createdAt = c.getValue().getCreatedAt();
            return new javafx.beans.property.SimpleStringProperty(
                    createdAt != null ? createdAt.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) : "");
        });
    }

    public void refreshPersons() {
        if (controller == null || personsTableView == null) return;
        var persons = controller.findAllPersons();
        personsTableView.setItems(FXCollections.observableArrayList(persons));
    }

    public void refreshEvents() {
        if (controller == null || eventsEntityTableView == null) return;
        var events = controller.findAllEvents();
        eventsEntityTableView.setItems(FXCollections.observableArrayList(events));
    }

    public void refreshSessions() {
        if (controller == null || sessionsEntityTableView == null) return;
        var sessions = controller.findAllSessions();
        sessionsEntityTableView.setItems(FXCollections.observableArrayList(sessions));
    }

    public void refreshTickets() {
        if (controller == null || ticketsEntityTableView == null) return;
        var tickets = controller.findAllTickets();
        ticketsEntityTableView.setItems(FXCollections.observableArrayList(tickets));
    }

    public void refreshSchedules() {
        if (controller == null || schedulesTableView == null) return;
        var schedules = controller.findAllSchedules();
        schedulesTableView.setItems(FXCollections.observableArrayList(schedules));
    }
}

