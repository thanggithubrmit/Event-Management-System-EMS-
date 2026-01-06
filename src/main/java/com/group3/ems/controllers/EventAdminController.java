package com.group3.ems.controllers;

/**
 * @author group3
 */

import com.group3.ems.models.Event;
import com.group3.ems.models.Person;
import com.group3.ems.models.Session;
import com.group3.ems.models.Ticket;
import com.group3.ems.models.enums.EventStatus;
import com.group3.ems.models.enums.EventType;
import com.group3.ems.models.enums.TicketType;
import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.models.enums.SessionStatus;
import com.group3.ems.models.enums.Role;
import com.group3.ems.repositories.EventRepository;
import com.group3.ems.repositories.PersonRepository;
import com.group3.ems.services.EventImageService;
import com.group3.ems.services.EventService;
import com.group3.ems.services.ReportService;
import com.group3.ems.services.SessionService;
import com.group3.ems.services.TicketService;
import com.group3.ems.utils.LocalStorageUtil;
import com.group3.ems.view_models.reports.EventAdminMvpReportData;

import java.math.BigDecimal;
import java.time.LocalDate;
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
    private final EventImageService eventImageService;

    public EventAdminController(EventService eventService,
                                SessionService sessionService,
                                TicketService ticketService,
                                ReportService reportService,
                                PersonRepository personRepository,
                                EventImageService eventImageService) {
        this.eventService = Objects.requireNonNull(eventService);
        this.sessionService = Objects.requireNonNull(sessionService);
        this.ticketService = Objects.requireNonNull(ticketService);
        this.reportService = Objects.requireNonNull(reportService);
        this.personRepository = Objects.requireNonNull(personRepository);
        this.eventImageService = Objects.requireNonNull(eventImageService);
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

    public List<EventRepository.EventAdminOverviewRow> findEventAdminOverviewRows(EventType type, EventStatus status, String searchText) {
        return eventService.findAdminOverviewRows(type, status, searchText);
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
        sessionService.cancelSessionsByEventIds(eventIds);
    }

    public List<Session> findSessionsForEvent(long eventId) {
        return sessionService.findByEventId(eventId);
    }

    public List<Session> findSessionsForEvent(long eventId, String searchText, SessionStatus status) {
        return sessionService.findByEventIdFiltered(eventId, searchText, status);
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

    public void updateSessionSchedule(long sessionId,
                                      java.time.LocalDateTime start,
                                      java.time.LocalDateTime end,
                                      String venue,
                                      int capacity) {
        sessionService.updateSessionSchedule(sessionId, start, end, venue, capacity, getCurrentActorIdOrNull());
    }

    public void updateSessionDetails(long sessionId, String title, String description, SessionStatus status) {
        sessionService.updateSessionDetails(sessionId, title, description, status, getCurrentActorIdOrNull());
    }

    public void updateSessionBasePrice(long sessionId, BigDecimal basePrice, long adminPersonId) {
        sessionService.updateSessionBasePrice(sessionId, basePrice, adminPersonId);
    }

    public void deleteSessions(List<Long> sessionIds) {
        sessionService.deleteSessionsByIds(sessionIds);
    }

    public void assignPresenterToSession(long sessionId, long presenterId) {
        sessionService.assignPresenterToSession(sessionId, presenterId, getCurrentActorIdOrNull());
    }

    public void removePresenterFromSession(long sessionId, long presenterId) {
        sessionService.removePresenterFromSession(sessionId, presenterId, getCurrentActorIdOrNull());
    }

    public List<Person> findPresentersForSession(long sessionId) {
        List<Long> presenterIds = sessionService.findPresenterIdsBySessionId(sessionId);
        return presenterIds.stream()
                .map(personRepository::findById)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .toList();
    }

    public List<Ticket> findTicketsForAdmin(Long eventId,
                                            Long sessionId,
                                            TicketStatus status,
                                            LocalDate dateFrom,
                                            LocalDate dateTo) {
        return ticketService.findTicketsForAdmin(eventId, sessionId, status, dateFrom, dateTo, null);
    }

    public List<Ticket> findTicketsForAdmin(Long eventId,
                                            Long sessionId,
                                            TicketStatus status,
                                            LocalDate dateFrom,
                                            LocalDate dateTo,
                                            String searchText) {
        return ticketService.findTicketsForAdmin(eventId, sessionId, status, dateFrom, dateTo, searchText);
    }

    public void updateTicketStatus(long ticketId, TicketStatus newStatus) {
        ticketService.updateTicketStatus(ticketId, newStatus);
    }

    public int generateTicketsForEvent(long eventId, TicketType type, BigDecimal price) {
        return ticketService.bulkGenerateTicketsForEvent(eventId, type, price);
    }

    public int generateTicketsForSession(long sessionId, TicketType type, BigDecimal price) {
        return ticketService.bulkGenerateTicketsForSession(sessionId, type, price);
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
        if ("Registration Trends".equalsIgnoreCase(reportType)) {
            return reportService.buildRegistrationTrendsReport(eventId, dateFrom, dateTo).stream()
                    .map(r -> new ReportRow(r.column1(), r.column2(), r.column3()))
                    .toList();
        }
        if ("Event Type Summary".equalsIgnoreCase(reportType)) {
            return reportService.buildEventTypeSummaryReport(dateFrom, dateTo).stream()
                    .map(r -> new ReportRow(r.column1(), r.column2(), r.column3()))
                    .toList();
        }
        return List.of();
    }

    public EventAdminMvpReportData buildMvpReportData(LocalDate from, LocalDate to, Long eventId) {
        return reportService.buildEventAdminMvp(from, to, eventId);
    }

    public Optional<Person> findPerson(long personId) {
        return personRepository.findById(personId);
    }

    public List<Person> findPresenters() {
        return personRepository.findAllByRole(Role.PRESENTER);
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

    public Map<Long, String> findPresenterNamesBySessionIds(List<Long> sessionIds) {
        return sessionService.findPresenterNamesBySessionIds(sessionIds);
    }

    /**
     * Upload an image for an event.
     * @param eventId the event ID
     * @param imageData the image data bytes
     * @param description optional description/caption
     * @param setAsPrimary whether to set this as the primary image
     */
    public void uploadEventImage(long eventId, byte[] imageData, String description, boolean setAsPrimary) {
        eventImageService.uploadImage(eventId, imageData, description, setAsPrimary, getCurrentActorIdOrNull());
    }

    private Long getCurrentActorIdOrNull() {
        return LocalStorageUtil.loadCurrentUser().map(LocalStorageUtil.CurrentUserContext::personId).orElse(null);
    }

    public record OverviewMetrics(long totalEvents,
                                  long activeSessions,
                                  long totalRegistrations,
                                  long upcomingEvents) {
    }

    public record ReportRow(String column1, String column2, String column3) {
    }
}

