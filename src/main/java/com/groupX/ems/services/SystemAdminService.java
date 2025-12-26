package com.groupX.ems.services;

/**
 * @author 13
 */

import com.groupX.ems.models.AuditLog;
import com.groupX.ems.models.Event;
import com.groupX.ems.models.Person;
import com.groupX.ems.models.Schedule;
import com.groupX.ems.models.Session;
import com.groupX.ems.models.Ticket;
import com.groupX.ems.models.enums.EventStatus;
import com.groupX.ems.models.enums.Role;
import com.groupX.ems.models.enums.TicketStatus;
import com.groupX.ems.repositories.AuditLogRepository;
import com.groupX.ems.view_models.SystemOverviewMetrics;
import com.groupX.ems.repositories.EventRepository;
import com.groupX.ems.repositories.PersonRepository;
import com.groupX.ems.repositories.ScheduleRepository;
import com.groupX.ems.repositories.SessionRepository;
import com.groupX.ems.repositories.TicketRepository;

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
        // Count total users (excluding VISITOR)
        long totalUsers = (long) personRepository.findAll().stream()
                .filter(p -> p.getRole() != Role.VISITOR)
                .count();
        
        long attendeesCount = (long) personRepository.findAllByRole(Role.ATTENDEE).size();
        long presentersCount = (long) personRepository.findAllByRole(Role.PRESENTER).size();
        long eventAdminsCount = (long) personRepository.findAllByRole(Role.EVENT_ADMIN).size();
        long systemAdminsCount = (long) personRepository.findAllByRole(Role.SYSTEM_ADMIN).size();
        
        // Count events by status - Include cancelled events for admin view
        List<Event> allEventsInclCancelled = eventRepository.findAllEventsIncludingCancelled();
        long totalEvents = allEventsInclCancelled.size();
        long scheduledEvents = allEventsInclCancelled.stream()
                .filter(e -> e.getStatus() == EventStatus.SCHEDULED)
                .count();
        long ongoingEvents = allEventsInclCancelled.stream()
                .filter(e -> e.getStatus() == EventStatus.ONGOING)
                .count();
        long completedEvents = allEventsInclCancelled.stream()
                .filter(e -> e.getStatus() == EventStatus.COMPLETED)
                .count();
        long cancelledEvents = allEventsInclCancelled.stream()
                .filter(e -> e.getStatus() == EventStatus.CANCELLED)
                .count();
        
        // Count tickets by status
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
}


