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
import com.groupX.ems.models.enums.Role;
import com.groupX.ems.models.enums.TicketStatus;
import com.groupX.ems.repositories.AuditLogRepository;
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

    public record SystemStatsReport(
            int totalEvents,
            int totalSessions,
            Map<Role, Long> usersPerRole,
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
}


