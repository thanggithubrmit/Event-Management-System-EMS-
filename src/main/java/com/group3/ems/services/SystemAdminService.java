package com.group3.ems.services;

/**
 * @author group3
 */

import com.group3.ems.models.AuditLog;
import com.group3.ems.models.Event;
import com.group3.ems.models.Person;
import com.group3.ems.models.Schedule;
import com.group3.ems.models.Session;
import com.group3.ems.models.Ticket;
import com.group3.ems.models.enums.EventStatus;
import com.group3.ems.models.enums.EventType;
import com.group3.ems.models.enums.Role;
import com.group3.ems.models.enums.SessionStatus;
import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.models.enums.TicketType;
import com.group3.ems.repositories.AuditLogRepository;
import com.group3.ems.view_models.SystemOverviewMetrics;
import com.group3.ems.repositories.EventRepository;
import com.group3.ems.repositories.PersonRepository;
import com.group3.ems.repositories.ScheduleRepository;
import com.group3.ems.repositories.SessionRepository;
import com.group3.ems.repositories.TicketRepository;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class SystemAdminService {

    private final PersonRepository personRepository;
    private final EventRepository eventRepository;
    private final SessionRepository sessionRepository;
    private final TicketRepository ticketRepository;
    private final ScheduleRepository scheduleRepository;
    private final AuditLogRepository auditLogRepository;

    public SystemAdminService(PersonRepository personRepository,
                              EventRepository eventRepository,
                              SessionRepository sessionRepository,
                              TicketRepository ticketRepository,
                              ScheduleRepository scheduleRepository,
                              AuditLogRepository auditLogRepository) {
        this.personRepository = Objects.requireNonNull(personRepository);
        this.eventRepository = Objects.requireNonNull(eventRepository);
        this.sessionRepository = Objects.requireNonNull(sessionRepository);
        this.ticketRepository = Objects.requireNonNull(ticketRepository);
        this.scheduleRepository = Objects.requireNonNull(scheduleRepository);
        this.auditLogRepository = Objects.requireNonNull(auditLogRepository);
    }

    public Person createPersonWithRole(Person person, Role role, long adminPersonId) {
        if (role == null || role == Role.VISITOR) {
            throw new IllegalArgumentException("Role must be a DB role (not VISITOR)");
        }
        person.setRole(role);
        Person created = personRepository.createPerson(person);
        personRepository.linkRole(created.getId(), role);
        auditLogRepository.log(buildLog(adminPersonId, "PERSON_CREATED", "PERSON", created.getId(),
                "{\"role\":\"" + role.name() + "\"}"));
        return created;
    }

    public void updatePerson(Person person, long adminPersonId) {
        if (person.getRole() == Role.VISITOR) {
            throw new IllegalArgumentException("Cannot set VISITOR role in DB");
        }
        personRepository.updatePerson(person);
        if (person.getRole() != null) {
            personRepository.linkRole(person.getId(), person.getRole());
        }
        auditLogRepository.log(buildLog(adminPersonId, "PERSON_UPDATED", "PERSON", person.getId(), null));
    }

    public void deletePerson(long personId, long adminPersonId) {
        personRepository.deletePerson(personId);
        auditLogRepository.log(buildLog(adminPersonId, "PERSON_DELETED", "PERSON", personId, null));
    }

    public List<Person> getAllPersons() {
        return personRepository.findAll();
    }

    public Optional<Person> getPersonById(long personId) {
        return personRepository.findById(personId);
    }

    public List<Person> getPersonsByRole(Role role) {
        return personRepository.findAllByRole(role);
    }

    public List<Event> getAllEvents() {
        return eventRepository.findAllEvents();
    }

    public List<Session> getAllSessions() {
        return sessionRepository.findAll();
    }

    public List<Ticket> getAllTickets() {
        return ticketRepository.findAll();
    }

    public List<Schedule> getAllSchedules() {
        return scheduleRepository.findAllSchedules();
    }

    // ===== Event CRUD =====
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
        // Soft delete: set status to CANCELLED, and cancel related sessions
        eventRepository.deleteEvent(eventId);
        sessionRepository.cancelSessionsByEventId(eventId);
        auditLogRepository.log(buildLog(adminPersonId, "EVENT_DELETED", "EVENT", eventId, null));
    }

    // ===== Session CRUD =====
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
        // Soft delete: set status to CANCELLED
        sessionRepository.deleteSession(sessionId);
        auditLogRepository.log(buildLog(adminPersonId, "SESSION_DELETED", "SESSION", sessionId, null));
    }

    // ===== Ticket CRUD =====
    public Ticket createTicket(Ticket ticket, long adminPersonId) {
        Ticket created = ticketRepository.createTicket(ticket);
        auditLogRepository.log(buildLog(adminPersonId, "TICKET_CREATED", "TICKET", created.getId(), null));
        return created;
    }

    public void updateTicketStatus(long ticketId, TicketStatus status, long adminPersonId) {
        ticketRepository.updateTicketStatus(ticketId, status);
        auditLogRepository.log(buildLog(adminPersonId, "TICKET_UPDATED", "TICKET", ticketId,
                "{\"status\":\"" + status.name() + "\"}"));
    }

    public void deleteTicket(long ticketId, long adminPersonId) {
        // Hard delete for tickets (they can be cancelled via status update)
        ticketRepository.delete(ticketId);
        auditLogRepository.log(buildLog(adminPersonId, "TICKET_DELETED", "TICKET", ticketId, null));
    }

    // ===== Schedule CRUD =====
    public Schedule createSchedule(Schedule schedule, long adminPersonId) {
        if (schedule.getCreatedAt() == null) {
            schedule.setCreatedAt(LocalDateTime.now());
        }
        Schedule created = scheduleRepository.createSchedule(schedule);
        auditLogRepository.log(buildLog(adminPersonId, "SCHEDULE_CREATED", "SCHEDULE", created.getId(), null));
        return created;
    }

    public void updateSchedule(Schedule schedule, long adminPersonId) {
        scheduleRepository.updateSchedule(schedule);
        auditLogRepository.log(buildLog(adminPersonId, "SCHEDULE_UPDATED", "SCHEDULE", schedule.getId(), null));
    }

    public void deleteSchedule(long scheduleId, long adminPersonId) {
        scheduleRepository.deleteSchedule(scheduleId);
        auditLogRepository.log(buildLog(adminPersonId, "SCHEDULE_DELETED", "SCHEDULE", scheduleId, null));
    }

    public Optional<Event> getEventById(long eventId) {
        return eventRepository.findById(eventId);
    }

    public Optional<Session> getSessionById(long sessionId) {
        return sessionRepository.findById(sessionId);
    }

    public Optional<Ticket> getTicketById(long ticketId) {
        return ticketRepository.findById(ticketId);
    }

    public Optional<Schedule> getScheduleById(long scheduleId) {
        return scheduleRepository.findById(scheduleId);
    }

    // ===== Filtering methods (in-memory filtering) =====
    public List<Person> filterPersons(String searchText, Role role) {
        List<Person> all = getAllPersons();
        return all.stream()
                .filter(p -> {
                    if (role != null && p.getRole() != role) return false;
                    if (searchText == null || searchText.trim().isEmpty()) return true;
                    String search = searchText.trim().toLowerCase();
                    String name = p.getFullName() != null ? p.getFullName().toLowerCase() : "";
                    String email = p.getEmail() != null ? p.getEmail().toLowerCase() : "";
                    String username = p.getUsername() != null ? p.getUsername().toLowerCase() : "";
                    return name.contains(search) || email.contains(search) || username.contains(search);
                })
                .toList();
    }

    public List<Event> filterEvents(String searchText, EventStatus status, EventType type) {
        // Use repository filtering if available, otherwise fall back to in-memory
        List<Event> all = eventRepository.findAllEventsIncludingCancelled();
        return all.stream()
                .filter(e -> {
                    if (status != null && e.getStatus() != status) return false;
                    if (type != null && e.getType() != type) return false;
                    if (searchText == null || searchText.trim().isEmpty()) return true;
                    String search = searchText.trim().toLowerCase();
                    String name = e.getName() != null ? e.getName().toLowerCase() : "";
                    String location = e.getLocation() != null ? e.getLocation().toLowerCase() : "";
                    return name.contains(search) || location.contains(search);
                })
                .toList();
    }

    public List<Session> filterSessions(String searchText, Long eventId, SessionStatus status) {
        List<Session> all = getAllSessions();
        return all.stream()
                .filter(s -> {
                    if (eventId != null && s.getEventId() != eventId) return false;
                    if (status != null && s.getStatus() != status) return false;
                    if (searchText == null || searchText.trim().isEmpty()) return true;
                    String search = searchText.trim().toLowerCase();
                    String title = s.getTitle() != null ? s.getTitle().toLowerCase() : "";
                    String venue = s.getVenue() != null ? s.getVenue().toLowerCase() : "";
                    return title.contains(search) || venue.contains(search);
                })
                .toList();
    }

    public List<Ticket> filterTickets(String searchText, TicketStatus status, TicketType type) {
        List<Ticket> all = getAllTickets();
        return all.stream()
                .filter(t -> {
                    if (status != null && t.getStatus() != status) return false;
                    if (type != null && t.getType() != type) return false;
                    if (searchText == null || searchText.trim().isEmpty()) return true;
                    String search = searchText.trim();
                    // Try to parse as number (ticket ID or attendee ID)
                    try {
                        long num = Long.parseLong(search);
                        if (t.getId() == num || t.getAttendeeId() == num || t.getSessionId() == num) return true;
                    } catch (NumberFormatException ignored) {}
                    return false;
                })
                .toList();
    }

    public List<Schedule> filterSchedules(String searchText) {
        List<Schedule> all = getAllSchedules();
        return all.stream()
                .filter(s -> {
                    if (searchText == null || searchText.trim().isEmpty()) return true;
                    String search = searchText.trim();
                    try {
                        long num = Long.parseLong(search);
                        if (s.getId() == num || s.getAttendeeId() == num || s.getSessionId() == num) return true;
                    } catch (NumberFormatException ignored) {}
                    return false;
                })
                .toList();
    }

    public SystemStatsReport generateSystemStats() {
        int totalEvents = eventRepository.findAllEvents().size();
        int totalSessions = sessionRepository.findAll().size();

        java.util.EnumMap<Role, Long> usersPerRole = new java.util.EnumMap<>(Role.class);
        for (Role role : Role.values()) {
            if (role == Role.VISITOR) continue;
            usersPerRole.put(role, (long) personRepository.findAllByRole(role).size());
        }

        Map<TicketStatus, Integer> ticketsByStatus = ticketRepository.countAllTicketsByStatus();
        return new SystemStatsReport(totalEvents, totalSessions, usersPerRole, ticketsByStatus);
    }

    public Path exportSystemStatsToCsv(Path outputDir) {
        try {
            Files.createDirectories(outputDir);
            SystemStatsReport report = generateSystemStats();
            StringBuilder sb = new StringBuilder();
            sb.append("totalEvents,totalSessions\n");
            sb.append(report.totalEvents()).append(",").append(report.totalSessions()).append("\n\n");

            sb.append("role,count\n");
            for (Map.Entry<Role, Long> e : report.usersPerRole().entrySet()) {
                sb.append(e.getKey().name()).append(",").append(e.getValue()).append("\n");
            }
            sb.append("\nstatus,count\n");
            for (Map.Entry<TicketStatus, Integer> e : report.ticketsByStatus().entrySet()) {
                sb.append(e.getKey().name()).append(",").append(e.getValue()).append("\n");
            }

            Path out = outputDir.resolve("system_stats.csv");
            Files.writeString(out, sb.toString(), StandardCharsets.UTF_8);
            return out;
        } catch (Exception e) {
            throw new RuntimeException("Could not export system stats", e);
        }
    }

    public List<AuditLog> getAllAuditLogs() {
        return auditLogRepository.findAll();
    }

    public List<AuditLog> getAuditLogsByActor(long personId) {
        return auditLogRepository.findByActor(personId);
    }

    public List<AuditLog> getAuditLogsByDateRange(LocalDateTime from, LocalDateTime to) {
        return auditLogRepository.findByDateRange(from, to);
    }

    public SystemOverviewMetrics getOverviewMetrics() {
        // Count persons by role - single query with GROUP BY
        Map<Role, Long> personsByRole = personRepository.countByRoleExcludingVisitor();
        long totalUsers = personsByRole.values().stream().mapToLong(Long::longValue).sum();
        long attendeesCount = personsByRole.getOrDefault(Role.ATTENDEE, 0L);
        long presentersCount = personsByRole.getOrDefault(Role.PRESENTER, 0L);
        long eventAdminsCount = personsByRole.getOrDefault(Role.EVENT_ADMIN, 0L);
        long systemAdminsCount = personsByRole.getOrDefault(Role.SYSTEM_ADMIN, 0L);
        
        // Count events by status - single query with GROUP BY
        Map<EventStatus, Long> eventsByStatus = eventRepository.countByStatus();
        long totalEvents = eventsByStatus.values().stream().mapToLong(Long::longValue).sum();
        long scheduledEvents = eventsByStatus.getOrDefault(EventStatus.SCHEDULED, 0L);
        long ongoingEvents = eventsByStatus.getOrDefault(EventStatus.ONGOING, 0L);
        long completedEvents = eventsByStatus.getOrDefault(EventStatus.COMPLETED, 0L);
        long cancelledEvents = eventsByStatus.getOrDefault(EventStatus.CANCELLED, 0L);
        
        // Count tickets by status - already optimized with single query
        Map<TicketStatus, Integer> ticketsByStatus = ticketRepository.countAllTicketsByStatus();
        long totalTickets = ticketsByStatus.values().stream().mapToLong(Integer::longValue).sum();
        long activeTickets = ticketsByStatus.getOrDefault(TicketStatus.ACTIVE, 0).longValue();
        long usedTickets = ticketsByStatus.getOrDefault(TicketStatus.USED, 0).longValue();
        long cancelledTickets = ticketsByStatus.getOrDefault(TicketStatus.CANCELLED, 0).longValue();
        
        return new SystemOverviewMetrics(
                totalUsers, attendeesCount, presentersCount, eventAdminsCount, systemAdminsCount,
                totalEvents, scheduledEvents, ongoingEvents, completedEvents, cancelledEvents,
                totalTickets, activeTickets, usedTickets, cancelledTickets
        );
    }

    public void changeUserRole(long personId, Role newRole, long adminPersonId) {
        if (newRole == null || newRole == Role.VISITOR) {
            throw new IllegalArgumentException("Cannot set VISITOR role");
        }
        Person person = personRepository.findById(personId)
                .orElseThrow(() -> new IllegalArgumentException("Person not found: " + personId));
        
        Role oldRole = person.getRole();
        
        // Business rule: prevent system admin from demoting themselves
        if (personId == adminPersonId && oldRole == Role.SYSTEM_ADMIN && newRole != Role.SYSTEM_ADMIN) {
            throw new IllegalStateException("System Admin cannot demote themselves");
        }
        
        person.setRole(newRole);
        personRepository.updatePerson(person);
        personRepository.linkRole(personId, newRole);
        auditLogRepository.log(buildLog(adminPersonId, "PERSON_ROLE_CHANGED", "PERSON", personId,
                "{\"oldRole\":\"" + (oldRole != null ? oldRole.name() : "null") + "\",\"newRole\":\"" + newRole.name() + "\"}"));
    }

    public List<AuditLog> getRecentAuditLogs(int limit) {
        return auditLogRepository.findLatest(limit);
    }

    public List<AuditLog> getRecentAuditLogsForUser(long personId, int limit) {
        List<AuditLog> allLogs = auditLogRepository.findByActor(personId);
        return allLogs.stream().limit(limit).toList();
    }

    public List<AuditLog> getAuditLogsByFilter(AuditLogFilter filter) {
        if (filter == null) {
            return auditLogRepository.findAll();
        }
        
        // For now, use simple filtering - could be enhanced with a combined repository method
        List<AuditLog> logs;
        if (filter.actorPersonId() != null) {
            logs = auditLogRepository.findByActor(filter.actorPersonId());
        } else if (filter.dateFrom() != null || filter.dateTo() != null) {
            logs = auditLogRepository.findByDateRange(
                    filter.dateFrom() != null ? filter.dateFrom().atStartOfDay() : null,
                    filter.dateTo() != null ? filter.dateTo().atTime(23, 59, 59) : null
            );
        } else {
            logs = auditLogRepository.findAll();
        }
        
        // Apply additional filters in memory
        if (filter.entityType() != null && !filter.entityType().trim().isEmpty()) {
            String entityTypeUpper = filter.entityType().trim().toUpperCase();
            logs = logs.stream()
                    .filter(log -> log.getEntityType() != null && log.getEntityType().toUpperCase().equals(entityTypeUpper))
                    .toList();
        }
        
        if (filter.actionType() != null && !filter.actionType().trim().isEmpty()) {
            String actionTypeUpper = filter.actionType().trim().toUpperCase();
            logs = logs.stream()
                    .filter(log -> log.getActionType() != null && log.getActionType().toUpperCase().equals(actionTypeUpper))
                    .toList();
        }
        
        return logs;
    }

    public record SystemStatsReport(
            int totalEvents,
            int totalSessions,
            Map<Role, Long> usersPerRole,
            Map<TicketStatus, Integer> ticketsByStatus
    ) {
    }

    public record AuditLogFilter(
            Long actorPersonId,
            java.time.LocalDate dateFrom,
            java.time.LocalDate dateTo,
            String entityType,
            String actionType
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


