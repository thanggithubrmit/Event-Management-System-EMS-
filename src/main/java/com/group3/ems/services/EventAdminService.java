package com.group3.ems.services;

/**
 * @author group3
 */

import com.group3.ems.models.Event;
import com.group3.ems.models.Session;
import com.group3.ems.models.Ticket;
import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.models.enums.TicketType;
import com.group3.ems.repositories.EventRepository;
import com.group3.ems.repositories.SessionRepository;
import com.group3.ems.repositories.TicketRepository;
import com.group3.ems.utils.AuditActions;
import com.group3.ems.utils.AuditDetailsBuilder;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class EventAdminService {

    private final EventRepository eventRepository;
    private final SessionRepository sessionRepository;
    private final TicketRepository ticketRepository;
    private final AuditLogService auditLogService;

    public EventAdminService(EventRepository eventRepository,
                             SessionRepository sessionRepository,
                             TicketRepository ticketRepository,
                             AuditLogService auditLogService) {
        this.eventRepository = Objects.requireNonNull(eventRepository);
        this.sessionRepository = Objects.requireNonNull(sessionRepository);
        this.ticketRepository = Objects.requireNonNull(ticketRepository);
        this.auditLogService = Objects.requireNonNull(auditLogService);
    }

    public Event createEvent(Event event, long adminPersonId) {
        Event created = eventRepository.createEvent(event);
        auditLogService.logAction(
                adminPersonId,
                AuditActions.EVENT_CREATED,
                "EVENT",
                created.getId(),
                Map.of("name", safe(event.getName()), "eventId", created.getId())
        );
        return created;
    }

    public void updateEvent(Event event, long adminPersonId) {
        eventRepository.updateEvent(event);
        auditLogService.logAction(
                adminPersonId,
                AuditActions.EVENT_UPDATED,
                "EVENT",
                event.getId(),
                AuditDetailsBuilder.simpleAfter(Map.of("eventId", event.getId()))
        );
    }

    public void deleteEvent(long eventId, long adminPersonId) {
        eventRepository.deleteEvent(eventId);
        sessionRepository.cancelSessionsByEventId(eventId);
        auditLogService.logAction(adminPersonId, AuditActions.EVENT_DELETED, "EVENT", eventId, Map.of("eventId", eventId));
    }

    public List<Event> getAllEventsForAdmin() {
        return eventRepository.findAllEvents();
    }

    public Session createSession(Session session, long adminPersonId) {
        Session created = sessionRepository.createSession(session);
        auditLogService.logAction(adminPersonId, AuditActions.SESSION_CREATED, "SESSION", created.getId(), Map.of("sessionId", created.getId()));
        return created;
    }

    public void updateSession(Session session, long adminPersonId) {
        sessionRepository.updateSession(session);
        auditLogService.logAction(adminPersonId, AuditActions.SESSION_UPDATED, "SESSION", session.getId(), AuditDetailsBuilder.simpleAfter(Map.of("sessionId", session.getId())));
    }

    public void deleteSession(long sessionId, long adminPersonId) {
        sessionRepository.deleteSession(sessionId);
        auditLogService.logAction(adminPersonId, AuditActions.SESSION_DELETED, "SESSION", sessionId, Map.of("sessionId", sessionId));
    }

    public List<Session> getSessionsForEvent(long eventId) {
        return sessionRepository.findByEventId(eventId);
    }

    public void assignPresenterToSession(long sessionId, long presenterId, long adminPersonId) {
        sessionRepository.assignPresenterToSession(sessionId, presenterId);
        auditLogService.logAction(adminPersonId, AuditActions.PRESENTER_ASSIGNED_TO_SESSION, "SESSION", sessionId, Map.of("sessionId", sessionId, "presenterId", presenterId));
    }

    public void updateSessionSchedule(long sessionId, LocalDateTime start, LocalDateTime end, String venue, int capacity, long adminPersonId) {
        sessionRepository.updateSessionSchedule(sessionId, start, end, venue, capacity);
        auditLogService.logAction(adminPersonId, AuditActions.SESSION_UPDATED, "SESSION", sessionId, AuditDetailsBuilder.simpleAfter(Map.of("sessionId", sessionId)));
    }

    public int generateTicketsForEvent(long eventId, TicketType type, BigDecimal price, long adminPersonId) {
        int created = ticketRepository.bulkGenerateTicketsForEvent(eventId, type, price);
        auditLogService.logAction(adminPersonId, AuditActions.TICKET_CREATED, "EVENT", eventId, Map.of("eventId", eventId, "createdCount", created));
        return created;
    }

    public void updateTicketStatus(long ticketId, TicketStatus status, long adminPersonId) {
        ticketRepository.updateTicketStatus(ticketId, status);
        auditLogService.logAction(adminPersonId, AuditActions.TICKET_STATUS_CHANGED, "TICKET", ticketId,
                AuditDetailsBuilder.forUpdate(List.of("status"), Map.of(), Map.of("status", status.name()), null));
    }

    public List<Ticket> getTicketsForEvent(long eventId) {
        return ticketRepository.findTicketsByEvent(eventId);
    }

    public List<Ticket> getTicketsForSession(long sessionId) {
        return ticketRepository.findTicketsBySession(sessionId);
    }

    public EventReport generateEventReport(long eventId) {
        int totalAttendees = eventRepository.countAttendeesForEvent(eventId);
        Map<Long, Integer> attendeesPerSession = eventRepository.countAttendeesPerSession(eventId);
        int totalTickets = eventRepository.countTicketsForEvent(eventId);
        Map<TicketStatus, Integer> ticketsByStatus = eventRepository.countTicketsByStatusForEvent(eventId);
        return new EventReport(eventId, totalAttendees, attendeesPerSession, totalTickets, ticketsByStatus);
    }

    public Path exportEventReportToCsv(long eventId, Path outputDir) {
        try {
            Files.createDirectories(outputDir);
            EventReport report = generateEventReport(eventId);
            StringBuilder sb = new StringBuilder();
            sb.append("eventId,totalAttendees,totalTickets\n");
            sb.append(report.eventId()).append(",").append(report.totalAttendees()).append(",").append(report.totalTickets()).append("\n\n");

            sb.append("sessionId,attendees\n");
            for (Map.Entry<Long, Integer> e : report.attendeesPerSession().entrySet()) {
                sb.append(e.getKey()).append(",").append(e.getValue()).append("\n");
            }
            sb.append("\nstatus,count\n");
            for (Map.Entry<TicketStatus, Integer> e : report.ticketsByStatus().entrySet()) {
                sb.append(e.getKey().name()).append(",").append(e.getValue()).append("\n");
            }

            Path out = outputDir.resolve("event_report_" + eventId + ".csv");
            Files.writeString(out, sb.toString(), StandardCharsets.UTF_8);
            return out;
        } catch (Exception e) {
            throw new RuntimeException("Could not export report", e);
        }
    }

    public record EventReport(
            long eventId,
            int totalAttendees,
            Map<Long, Integer> attendeesPerSession,
            int totalTickets,
            Map<TicketStatus, Integer> ticketsByStatus
    ) {
    }

    private String safe(String s) {
        return s == null ? "" : s.replace("\"", "\\\"");
    }
}


