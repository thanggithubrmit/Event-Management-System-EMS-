package com.group3.ems.services;

/**
 * @author group3
 */

import com.group3.ems.models.AuditLog;
import com.group3.ems.models.Event;
import com.group3.ems.models.Session;
import com.group3.ems.models.Ticket;
import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.models.enums.TicketType;
import com.group3.ems.repositories.AuditLogRepository;
import com.group3.ems.repositories.EventRepository;
import com.group3.ems.repositories.SessionRepository;
import com.group3.ems.repositories.TicketRepository;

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
    private final AuditLogRepository auditLogRepository;

    public EventAdminService(EventRepository eventRepository,
                             SessionRepository sessionRepository,
                             TicketRepository ticketRepository,
                             AuditLogRepository auditLogRepository) {
        this.eventRepository = Objects.requireNonNull(eventRepository);
        this.sessionRepository = Objects.requireNonNull(sessionRepository);
        this.ticketRepository = Objects.requireNonNull(ticketRepository);
        this.auditLogRepository = Objects.requireNonNull(auditLogRepository);
    }

    public Event createEvent(Event event, long adminPersonId) {
        Event created = eventRepository.createEvent(event);
        auditLogRepository.log(buildLog(adminPersonId, "EVENT_CREATED", "EVENT", created.getId(),
                "{\"name\":\"" + safe(event.getName()) + "\"}"));
        return created;
    }

    public void updateEvent(Event event, long adminPersonId) {
        eventRepository.updateEvent(event);
        auditLogRepository.log(buildLog(adminPersonId, "EVENT_UPDATED", "EVENT", event.getId(), null));
    }

    public void deleteEvent(long eventId, long adminPersonId) {
        eventRepository.deleteEvent(eventId);
        sessionRepository.cancelSessionsByEventId(eventId);
        auditLogRepository.log(buildLog(adminPersonId, "EVENT_DELETED", "EVENT", eventId, null));
    }

    public List<Event> getAllEventsForAdmin() {
        return eventRepository.findAllEvents();
    }

    public Session createSession(Session session, long adminPersonId) {
        Session created = sessionRepository.createSession(session);
        auditLogRepository.log(buildLog(adminPersonId, "SESSION_CREATED", "SESSION", created.getId(), null));
        return created;
    }

    public void updateSession(Session session, long adminPersonId) {
        sessionRepository.updateSession(session);
        auditLogRepository.log(buildLog(adminPersonId, "SESSION_UPDATED", "SESSION", session.getId(), null));
    }

    public void deleteSession(long sessionId, long adminPersonId) {
        sessionRepository.deleteSession(sessionId);
        auditLogRepository.log(buildLog(adminPersonId, "SESSION_DELETED", "SESSION", sessionId, null));
    }

    public List<Session> getSessionsForEvent(long eventId) {
        return sessionRepository.findByEventId(eventId);
    }

    public void assignPresenterToSession(long sessionId, long presenterId, long adminPersonId) {
        sessionRepository.assignPresenterToSession(sessionId, presenterId);
        auditLogRepository.log(buildLog(adminPersonId, "SESSION_PRESENTER_ASSIGNED", "SESSION", sessionId,
                "{\"presenterId\":" + presenterId + "}"));
    }

    public void updateSessionSchedule(long sessionId, LocalDateTime start, LocalDateTime end, String venue, int capacity, long adminPersonId) {
        sessionRepository.updateSessionSchedule(sessionId, start, end, venue, capacity);
        auditLogRepository.log(buildLog(adminPersonId, "SESSION_SCHEDULE_UPDATED", "SESSION", sessionId, null));
    }

    public int generateTicketsForEvent(long eventId, TicketType type, BigDecimal price, long adminPersonId) {
        int created = ticketRepository.bulkGenerateTicketsForEvent(eventId, type, price);
        auditLogRepository.log(buildLog(adminPersonId, "TICKETS_GENERATED", "EVENT", eventId,
                "{\"created\":" + created + "}"));
        return created;
    }

    public void updateTicketStatus(long ticketId, TicketStatus status, long adminPersonId) {
        ticketRepository.updateTicketStatus(ticketId, status);
        auditLogRepository.log(buildLog(adminPersonId, "TICKET_STATUS_UPDATED", "TICKET", ticketId,
                "{\"status\":\"" + status.name() + "\"}"));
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

    private AuditLog buildLog(long actorId, String actionType, String entityType, long entityId, String detailsJson) {
        AuditLog log = new AuditLog();
        log.setActorPersonId(actorId);
        log.setActionType(actionType);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(detailsJson);
        log.setCreatedAt(LocalDateTime.now());
        return log;
    }

    private String safe(String s) {
        return s == null ? "" : s.replace("\"", "\\\"");
    }
}


