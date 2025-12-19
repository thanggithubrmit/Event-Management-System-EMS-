package com.groupX.ems.controllers;

/**
 * @author 13
 */

import com.groupX.ems.models.Event;
import com.groupX.ems.models.Person;
import com.groupX.ems.models.Session;
import com.groupX.ems.models.Ticket;
import com.groupX.ems.models.enums.EventStatus;
import com.groupX.ems.models.enums.EventType;
import com.groupX.ems.models.enums.TicketStatus;
import com.groupX.ems.models.enums.SessionStatus;
import com.groupX.ems.repositories.PersonRepository;
import com.groupX.ems.services.EventService;
import com.groupX.ems.services.ReportService;
import com.groupX.ems.services.SessionService;
import com.groupX.ems.services.TicketService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class EventAdminController {

    private final EventService eventService;
    private final SessionService sessionService;
    private final TicketService ticketService;
    private final ReportService reportService;
    private final PersonRepository personRepository;

    public EventAdminController(EventService eventService,
                                SessionService sessionService,
                                TicketService ticketService,
                                ReportService reportService,
                                PersonRepository personRepository) {
        this.eventService = Objects.requireNonNull(eventService);
        this.sessionService = Objects.requireNonNull(sessionService);
        this.ticketService = Objects.requireNonNull(ticketService);
        this.reportService = Objects.requireNonNull(reportService);
        this.personRepository = Objects.requireNonNull(personRepository);
    }

    public OverviewMetrics getOverviewMetrics() {
        long totalEvents = eventService.countAllEvents();
        long activeSessions = sessionService.countActiveSessions();
        long totalRegistrations = ticketService.countActiveRegistrations();
        long upcomingEvents = eventService.countUpcomingEvents(LocalDate.now());
        return new OverviewMetrics(totalEvents, activeSessions, totalRegistrations, upcomingEvents);
    }

    public List<Event> findEventsForAdmin(EventType type, EventStatus status, String searchText) {
        return eventService.findEventsByAdminFilters(type, status, searchText);
    }

    public Event createEvent(Event event) {
        event.setId(0);
        return eventService.saveOrUpdateEvent(event);
    }

    public Event updateEvent(Event event) {
        return eventService.saveOrUpdateEvent(event);
    }

    public void deleteEvents(List<Long> eventIds) {
        eventService.deleteEventsByIds(eventIds);
    }

    public List<Session> findSessionsForEvent(long eventId) {
        return sessionService.findByEventId(eventId);
    }

    public Session createSession(Session session, long eventId) {
        session.setId(0);
        session.setEventId(eventId);
        if (session.getStatus() == null) {
            session.setStatus(SessionStatus.SCHEDULED);
        }
        return sessionService.saveOrUpdateSession(session);
    }

    public Session updateSession(Session session) {
        return sessionService.saveOrUpdateSession(session);
    }

    public void deleteSessions(List<Long> sessionIds) {
        sessionService.deleteSessionsByIds(sessionIds);
    }

    public void assignPresenterToSession(long sessionId, long presenterId) {
        sessionService.assignPresenterToSession(sessionId, presenterId);
    }

    public List<Ticket> findTicketsForAdmin(Long eventId,
                                            TicketStatus status,
                                            LocalDate dateFrom,
                                            LocalDate dateTo) {
        return ticketService.findTicketsForAdmin(eventId, status, dateFrom, dateTo);
    }

    public void updateTicketStatus(long ticketId, TicketStatus newStatus) {
        ticketService.updateTicketStatus(ticketId, newStatus);
    }

    public List<ReportRow> generateReport(String reportType,
                                         Long eventId,
                                         LocalDate dateFrom,
                                         LocalDate dateTo) {
        if ("Event Attendance".equalsIgnoreCase(reportType)) {
            return reportService.buildEventAttendanceReport(eventId, dateFrom, dateTo).stream()
                    .map(r -> new ReportRow(r.column1(), r.column2(), r.column3()))
                    .toList();
        }
        if ("Session Occupancy".equalsIgnoreCase(reportType)) {
            return reportService.buildSessionOccupancyReport(eventId, dateFrom, dateTo).stream()
                    .map(r -> new ReportRow(r.column1(), r.column2(), r.column3()))
                    .toList();
        }
        if ("Ticket Usage".equalsIgnoreCase(reportType)) {
            return reportService.buildTicketUsageReport(eventId, dateFrom, dateTo).stream()
                    .map(r -> new ReportRow(r.column1(), r.column2(), r.column3()))
                    .toList();
        }
        return List.of();
    }

    public Optional<Person> findPerson(long personId) {
        return personRepository.findById(personId);
    }

    public Optional<Session> findSession(long sessionId) {
        return sessionService.findById(sessionId);
    }

    public Optional<Event> findEvent(long eventId) {
        return eventService.findById(eventId);
    }

    public Map<Long, Integer> countRegisteredBySessionIds(List<Long> sessionIds) {
        return ticketService.countRegisteredBySessionIds(sessionIds);
    }

    public record OverviewMetrics(long totalEvents,
                                  long activeSessions,
                                  long totalRegistrations,
                                  long upcomingEvents) {
    }

    public record ReportRow(String column1, String column2, String column3) {
    }
}

