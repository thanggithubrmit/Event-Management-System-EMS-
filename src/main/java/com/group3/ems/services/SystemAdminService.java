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
import com.group3.ems.models.enums.NotificationType;
import com.group3.ems.models.enums.Role;
import com.group3.ems.models.enums.SessionStatus;
import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.models.enums.TicketType;
import com.group3.ems.view_models.SystemOverviewMetrics;
import com.group3.ems.view_models.reports.GlobalReportResult;
import com.group3.ems.view_models.reports.GlobalReportType;
import com.group3.ems.repositories.EventRepository;
import com.group3.ems.repositories.PersonRepository;
import com.group3.ems.repositories.PresenterSessionRepository;
import com.group3.ems.repositories.ScheduleRepository;
import com.group3.ems.repositories.SessionRepository;
import com.group3.ems.repositories.TicketRepository;
import com.group3.ems.repositories.SystemAdminRepository;
import com.group3.ems.utils.AuditActions;
import com.group3.ems.utils.AuditDetailsBuilder;
import com.group3.ems.utils.ValidationUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class SystemAdminService {

    private final PersonRepository personRepository;
    private final SystemAdminRepository systemAdminRepository;
    private final EventRepository eventRepository;
    private final SessionRepository sessionRepository;
    private final PresenterSessionRepository presenterSessionRepository;
    private final TicketRepository ticketRepository;
    private final ScheduleRepository scheduleRepository;
    private final AuditLogService auditLogService;
    private final TicketService ticketService;
    private final NotificationService notificationService;
    private static final LocalDate MIN_DOB = LocalDate.of(1900, 1, 1);

    public SystemAdminService(PersonRepository personRepository,
                              SystemAdminRepository systemAdminRepository,
                              EventRepository eventRepository,
                              SessionRepository sessionRepository,
                              PresenterSessionRepository presenterSessionRepository,
                              TicketRepository ticketRepository,
                              ScheduleRepository scheduleRepository,
                              AuditLogService auditLogService,
                              TicketService ticketService,
                              NotificationService notificationService) {
        this.personRepository = Objects.requireNonNull(personRepository);
        this.systemAdminRepository = Objects.requireNonNull(systemAdminRepository);
        this.eventRepository = Objects.requireNonNull(eventRepository);
        this.sessionRepository = Objects.requireNonNull(sessionRepository);
        this.presenterSessionRepository = Objects.requireNonNull(presenterSessionRepository);
        this.ticketRepository = Objects.requireNonNull(ticketRepository);
        this.scheduleRepository = Objects.requireNonNull(scheduleRepository);
        this.auditLogService = Objects.requireNonNull(auditLogService);
        this.ticketService = Objects.requireNonNull(ticketService);
        this.notificationService = Objects.requireNonNull(notificationService);
    }

    public Person createPersonWithRole(Person person, Role role, long adminPersonId) {
        if (role == null || role == Role.VISITOR) {
            throw new IllegalArgumentException("Role must be a DB role (not VISITOR)");
        }
        person.setRole(role);
        Person created = personRepository.createPerson(person);
        personRepository.linkRole(created.getId(), role);
        auditLogService.logAction(
                adminPersonId,
                AuditActions.PERSON_CREATED,
                "PERSON",
                created.getId(),
                java.util.Map.of(
                        "role", role.name(),
                        "personId", created.getId(),
                        "username", created.getUsername() != null ? created.getUsername() : ""
                )
        );
        return created;
    }

    public void updatePerson(Person person, long adminPersonId) {
        validatePerson(person);
        if (person.getRole() == Role.VISITOR) {
            throw new IllegalArgumentException("Cannot set VISITOR role in DB");
        }
        Person before = personRepository.findById(person.getId())
                .orElseThrow(() -> new IllegalArgumentException("Person not found: " + person.getId()));
        // System admin update: preserve password_hash unless explicitly provided
        systemAdminRepository.updatePersonAsSystemAdmin(person);
        if (person.getRole() != null) {
            personRepository.linkRole(person.getId(), person.getRole());
        }
        Person after = personRepository.findById(person.getId()).orElse(before);
        auditLogService.logAction(
                adminPersonId,
                AuditActions.PERSON_UPDATED,
                "PERSON",
                person.getId(),
                AuditDetailsBuilder.forUpdate(
                        java.util.List.of("fullName", "email", "phone", "username", "role"),
                        java.util.Map.of(
                                "fullName", before.getFullName(),
                                "email", before.getEmail(),
                                "phone", before.getPhone(),
                                "username", before.getUsername(),
                                "role", before.getRole() != null ? before.getRole().name() : null
                        ),
                        java.util.Map.of(
                                "fullName", after.getFullName(),
                                "email", after.getEmail(),
                                "phone", after.getPhone(),
                                "username", after.getUsername(),
                                "role", after.getRole() != null ? after.getRole().name() : null
                        ),
                        null
                )
        );
    }

    private void validatePerson(Person p) {
        if (p == null) {
            throw validationFailed("person", "is required");
        }
        ValidationUtil.requireLengthBetween("fullName", p.getFullName(), 1, 200);

        LocalDate dob = p.getDob();
        if (dob != null) {
            if (dob.isAfter(LocalDate.now())) {
                throw validationFailed("dateOfBirth", "must not be in the future");
            }
            if (dob.isBefore(MIN_DOB)) {
                throw validationFailed("dateOfBirth", "must be on or after " + MIN_DOB);
            }
        }

        String email = ValidationUtil.requireNonBlank("email", p.getEmail());
        if (!ValidationUtil.isValidEmail(email)) {
            throw validationFailed("email", "is not valid");
        }

        String username = ValidationUtil.requireNonBlank("username", p.getUsername());
        if (!ValidationUtil.isValidUsername(username)) {
            throw validationFailed("username", "must be 3-50 characters and contain only letters, numbers, or underscore");
        }

        String phone = p.getPhone() != null ? p.getPhone().trim() : "";
        if (!phone.isBlank() && !ValidationUtil.isValidPhone(phone)) {
            throw validationFailed("phone", "is not valid");
        }
    }

    private IllegalArgumentException validationFailed(String field, String message) {
        return new IllegalArgumentException("Validation failed: " + field + " - " + message);
    }

    public void deletePerson(long personId, long adminPersonId) {
        Person before = personRepository.findById(personId).orElse(null);
        personRepository.deletePerson(personId);
        auditLogService.logAction(
                adminPersonId,
                AuditActions.PERSON_DELETED,
                "PERSON",
                personId,
                before != null ? AuditDetailsBuilder.simpleBefore(java.util.Map.of(
                        "fullName", before.getFullName(),
                        "username", before.getUsername(),
                        "role", before.getRole() != null ? before.getRole().name() : null
                )) : java.util.Map.of()
        );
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
        auditLogService.logAction(
                adminPersonId,
                AuditActions.EVENT_CREATED,
                "EVENT",
                created.getId(),
                java.util.Map.of(
                        "name", event != null ? safe(event.getName()) : "",
                        "eventId", created.getId()
                )
        );
        return created;
    }

    public void updateEvent(Event event, long adminPersonId) {
        Event before = eventRepository.findById(event.getId()).orElse(null);
        eventRepository.updateEvent(event);
        Event after = eventRepository.findById(event.getId()).orElse(event);
        auditLogService.logAction(
                adminPersonId,
                AuditActions.EVENT_UPDATED,
                "EVENT",
                event.getId(),
                AuditDetailsBuilder.forUpdate(
                        java.util.List.of("name", "type", "description", "startDate", "endDate", "location", "status", "capacity"),
                        before != null ? java.util.Map.of(
                                "name", before.getName(),
                                "type", before.getType() != null ? before.getType().name() : null,
                                "description", before.getDescription(),
                                "startDate", before.getStartDate(),
                                "endDate", before.getEndDate(),
                                "location", before.getLocation(),
                                "status", before.getStatus() != null ? before.getStatus().name() : null,
                                "capacity", before.getCapacity()
                        ) : java.util.Map.of(),
                        java.util.Map.of(
                                "name", after.getName(),
                                "type", after.getType() != null ? after.getType().name() : null,
                                "description", after.getDescription(),
                                "startDate", after.getStartDate(),
                                "endDate", after.getEndDate(),
                                "location", after.getLocation(),
                                "status", after.getStatus() != null ? after.getStatus().name() : null,
                                "capacity", after.getCapacity()
                        ),
                        null
                )
        );
        if (before != null && before.getStatus() != null && after.getStatus() != null && before.getStatus() != after.getStatus()) {
            auditLogService.logAction(
                    adminPersonId,
                    AuditActions.EVENT_STATUS_CHANGED,
                    "EVENT",
                    event.getId(),
                    AuditDetailsBuilder.forUpdate(
                            java.util.List.of("status"),
                            java.util.Map.of("status", before.getStatus().name()),
                            java.util.Map.of("status", after.getStatus().name()),
                            null
                    )
            );

            // Notifications: event status changed (CANCELLED / POSTPONED / COMPLETED) to all affected attendees/presenters (non-blocking)
            try {
                if (after.getStatus() == EventStatus.CANCELLED
                        || after.getStatus() == EventStatus.COMPLETED) {
                    long eventId = after.getId();
                    List<Long> attendeeIds = ticketRepository.findAttendeeIdsRegisteredForEvent(eventId);
                    List<Long> presenterIds = presenterSessionRepository.findPresenterIdsByEventId(eventId);

                    String msg = "Event \"" + safe(after.getName()) + "\" status changed to " + after.getStatus().name() + ".";
                    NotificationType ntype = after.getStatus() == EventStatus.COMPLETED ? NotificationType.INFO : NotificationType.ALERT;
                    notificationService.createNotifications(attendeeIds, "Event status changed", msg, ntype, "EVENT", eventId, adminPersonId);
                    notificationService.createNotifications(presenterIds, "Event status changed", msg, ntype, "EVENT", eventId, adminPersonId);
                }
            } catch (Exception ignored) {
            }
        }
    }

    public void deleteEvent(long eventId, long adminPersonId) {
        // Soft delete: set status to CANCELLED, and cancel related sessions
        Event before = eventRepository.findById(eventId).orElse(null);
        eventRepository.deleteEvent(eventId);
        sessionRepository.cancelSessionsByEventId(eventId);
        auditLogService.logAction(
                adminPersonId,
                AuditActions.EVENT_DELETED,
                "EVENT",
                eventId,
                java.util.Map.of("eventId", eventId)
        );

        // Notification: event cancelled -> affected attendees/presenters (non-blocking)
        try {
            List<Long> attendeeIds = ticketRepository.findAttendeeIdsRegisteredForEvent(eventId);
            List<Long> presenterIds = presenterSessionRepository.findPresenterIdsByEventId(eventId);
            String name = before != null ? safe(before.getName()) : "";
            String msg = "Event" + (!name.isBlank() ? (" \"" + name + "\"") : "") + " has been cancelled.";
            notificationService.createNotifications(attendeeIds, "Event cancelled", msg, NotificationType.ALERT, "EVENT", eventId, adminPersonId);
            notificationService.createNotifications(presenterIds, "Event cancelled", msg, NotificationType.ALERT, "EVENT", eventId, adminPersonId);
        } catch (Exception ignored) {
        }
    }

    // ===== Presenter assignment (System Admin) =====
    public void assignPresenterToSession(long sessionId, long presenterId, long adminPersonId) {
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));
        if (session.getStatus() == SessionStatus.CANCELLED) {
            throw new IllegalStateException("Cannot assign presenter to a CANCELLED session");
        }
        presenterSessionRepository.addPresenterToSession(presenterId, sessionId);
        auditLogService.logAction(
                adminPersonId,
                AuditActions.PRESENTER_ASSIGNED_TO_SESSION,
                "SESSION",
                sessionId,
                java.util.Map.of("sessionId", sessionId, "presenterId", presenterId)
        );

        // Notification: presenter assigned (non-blocking)
        try {
            String eventName = eventRepository.findById(session.getEventId()).map(ev -> safe(ev.getName())).orElse("");
            notificationService.createNotification(
                    presenterId,
                    "Assigned to a session",
                    "You have been assigned to session \"" + safe(session.getTitle()) + "\""
                            + (!eventName.isBlank() ? (" in event \"" + eventName + "\".") : "."),
                    NotificationType.INFO,
                    "SESSION",
                    sessionId,
                    adminPersonId
            );
        } catch (Exception ignored) {
        }
    }

    public void removePresenterFromSession(long sessionId, long presenterId, long adminPersonId) {
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));
        presenterSessionRepository.removePresenterFromSession(presenterId, sessionId);
        auditLogService.logAction(
                adminPersonId,
                AuditActions.PRESENTER_REMOVED_FROM_SESSION,
                "SESSION",
                sessionId,
                java.util.Map.of("sessionId", sessionId, "presenterId", presenterId)
        );

        // Notification: presenter removed (non-blocking)
        try {
            String eventName = eventRepository.findById(session.getEventId()).map(ev -> safe(ev.getName())).orElse("");
            notificationService.createNotification(
                    presenterId,
                    "Removed from session",
                    "You have been removed from session \"" + safe(session.getTitle()) + "\""
                            + (!eventName.isBlank() ? (" in event \"" + eventName + "\".") : "."),
                    NotificationType.WARNING,
                    "SESSION",
                    sessionId,
                    adminPersonId
            );
        } catch (Exception ignored) {
        }
    }

    // ===== Session CRUD =====
    public Session createSession(Session session, long adminPersonId) {
        Session created = sessionRepository.createSession(session);
        auditLogService.logAction(
                adminPersonId,
                AuditActions.SESSION_CREATED,
                "SESSION",
                created.getId(),
                java.util.Map.of(
                        "sessionId", created.getId(),
                        "eventId", created.getEventId(),
                        "title", created.getTitle() != null ? created.getTitle() : ""
                )
        );
        return created;
    }

    public void updateSession(Session session, long adminPersonId) {
        // Audit base price updates if changed
        BigDecimal oldBase = BigDecimal.ZERO;
        if (session != null && session.getId() > 0) {
            Optional<Session> existing = sessionRepository.findById(session.getId());
            if (existing.isPresent()) {
                oldBase = normalizeMoney(existing.get().getBasePrice());
            }
        }
        BigDecimal newBase = normalizeMoney(session != null ? session.getBasePrice() : null);

        sessionRepository.updateSession(session);
        auditLogService.logAction(
                adminPersonId,
                AuditActions.SESSION_UPDATED,
                "SESSION",
                session.getId(),
                AuditDetailsBuilder.forUpdate(
                        java.util.List.of("eventId", "title", "description", "startTime", "endTime", "venue", "capacity", "status", "basePrice"),
                        java.util.Map.of("basePrice", oldBase.toPlainString()),
                        java.util.Map.of("basePrice", newBase.toPlainString()),
                        null
                )
        );

        if (oldBase.compareTo(newBase) != 0) {
            auditLogService.logAction(
                    adminPersonId,
                    AuditActions.SESSION_BASE_PRICE_UPDATED,
                    "SESSION",
                    session.getId(),
                    AuditDetailsBuilder.forUpdate(
                            java.util.List.of("basePrice"),
                            java.util.Map.of("basePrice", oldBase.toPlainString()),
                            java.util.Map.of("basePrice", newBase.toPlainString()),
                            null
                    )
            );
        }
    }

    public void deleteSession(long sessionId, long adminPersonId) {
        // Soft delete: set status to CANCELLED
        sessionRepository.deleteSession(sessionId);
        auditLogService.logAction(
                adminPersonId,
                AuditActions.SESSION_DELETED,
                "SESSION",
                sessionId,
                java.util.Map.of("sessionId", sessionId)
        );
    }

    // ===== Ticket CRUD =====
    public Ticket createTicket(Ticket ticket, long adminPersonId) {
        // If ticket price is not explicitly provided, auto-calculate from session.basePrice + ticket type.
        if (ticket.getPrice() == null) {
            long sessionId = ticket.getSessionId();
            Optional<Session> sessionOpt = sessionRepository.findById(sessionId);
            if (sessionOpt.isEmpty()) {
                throw new IllegalArgumentException("Session not found: " + sessionId);
            }
            TicketType type = ticket.getType() != null ? ticket.getType() : TicketType.STANDARD;
            BigDecimal price = ticketService.calculateTicketPrice(sessionOpt.get(), type);
            ticket.setType(type);
            ticket.setPrice(price);
        }
        Ticket created = ticketRepository.createTicket(ticket);
        auditLogService.logAction(
                adminPersonId,
                AuditActions.TICKET_CREATED,
                "TICKET",
                created.getId(),
                java.util.Map.of(
                        "attendeeId", created.getAttendeeId(),
                        "sessionId", created.getSessionId(),
                        "ticketType", created.getType() != null ? created.getType().name() : "STANDARD",
                        "price", normalizeMoney(created.getPrice()).toPlainString()
                )
        );
        return created;
    }

    private BigDecimal normalizeMoney(BigDecimal v) {
        BigDecimal bd = v != null ? v : BigDecimal.ZERO;
        if (bd.compareTo(BigDecimal.ZERO) < 0) bd = BigDecimal.ZERO;
        return bd.setScale(2, RoundingMode.HALF_UP);
    }

    public void updateTicketStatus(long ticketId, TicketStatus status, long adminPersonId) {
        ticketRepository.updateTicketStatus(ticketId, status);
        auditLogService.logAction(
                adminPersonId,
                AuditActions.TICKET_STATUS_CHANGED,
                "TICKET",
                ticketId,
                AuditDetailsBuilder.forUpdate(
                        java.util.List.of("status"),
                        java.util.Map.of(),
                        java.util.Map.of("status", status.name()),
                        null
                )
        );
    }

    public void deleteTicket(long ticketId, long adminPersonId) {
        // Hard delete for tickets (they can be cancelled via status update)
        ticketRepository.delete(ticketId);
        auditLogService.logAction(
                adminPersonId,
                AuditActions.TICKET_DELETED,
                "TICKET",
                ticketId,
                java.util.Map.of("ticketId", ticketId)
        );
    }

    // ===== Schedule CRUD =====
    public Schedule createSchedule(Schedule schedule, long adminPersonId) {
        if (schedule.getCreatedAt() == null) {
            schedule.setCreatedAt(LocalDateTime.now());
        }
        Schedule created = scheduleRepository.createSchedule(schedule);
        auditLogService.logAction(
                adminPersonId,
                "SCHEDULE_CREATED",
                "SCHEDULE",
                created.getId(),
                java.util.Map.of("scheduleId", created.getId(), "attendeeId", created.getAttendeeId(), "sessionId", created.getSessionId())
        );
        return created;
    }

    public void updateSchedule(Schedule schedule, long adminPersonId) {
        scheduleRepository.updateSchedule(schedule);
        auditLogService.logAction(
                adminPersonId,
                "SCHEDULE_UPDATED",
                "SCHEDULE",
                schedule.getId(),
                java.util.Map.of("scheduleId", schedule.getId())
        );
    }

    public void deleteSchedule(long scheduleId, long adminPersonId) {
        scheduleRepository.deleteSchedule(scheduleId);
        auditLogService.logAction(
                adminPersonId,
                "SCHEDULE_DELETED",
                "SCHEDULE",
                scheduleId,
                java.util.Map.of("scheduleId", scheduleId)
        );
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

            // Export is a meaningful action; log it
            auditLogService.logAction(
                    null,
                    AuditActions.EXPORT_REPORT,
                    "REPORT",
                    null,
                    AuditDetailsBuilder.forExport("SYSTEM_STATS", Map.of(), 0)
            );
            return out;
        } catch (Exception e) {
            throw new RuntimeException("Could not export system stats", e);
        }
    }

    public Path exportAuditLogsToCsv(List<AuditLog> logs,
                                    Path outputFile,
                                    Long actorPersonId,
                                    Map<String, Object> filters) {
        try {
            Objects.requireNonNull(outputFile, "outputFile");
            if (outputFile.getParent() != null) {
                Files.createDirectories(outputFile.getParent());
            }

            List<AuditLog> safeLogs = logs != null ? logs : List.of();
            java.util.ArrayList<String[]> rows = new java.util.ArrayList<>();
            rows.add(new String[]{"timestamp", "actorId", "actionType", "entityType", "entityId", "details"});
            for (AuditLog log : safeLogs) {
                rows.add(new String[]{
                        log.getCreatedAt() != null ? log.getCreatedAt().toString() : "",
                        log.getActorPersonId() != null ? String.valueOf(log.getActorPersonId()) : "",
                        log.getActionType() != null ? log.getActionType() : "",
                        log.getEntityType() != null ? log.getEntityType() : "",
                        log.getEntityId() != null ? String.valueOf(log.getEntityId()) : "",
                        log.getDetails() != null ? log.getDetails() : ""
                });
            }

            com.group3.ems.utils.CsvExportUtil.writeCsv(outputFile, rows);

            auditLogService.logAction(
                    actorPersonId,
                    AuditActions.EXPORT_AUDIT_LOG,
                    "AUDIT_LOG",
                    null,
                    AuditDetailsBuilder.forExport("AUDIT_LOG", filters != null ? filters : Map.of(), safeLogs.size() - 1)
            );

            return outputFile;
        } catch (Exception e) {
            throw new RuntimeException("Could not export audit logs", e);
        }
    }

    public Path exportReportToCsv(List<String[]> rows,
                                 Path outputFile,
                                 Long actorPersonId,
                                 String reportType,
                                 Map<String, Object> filters) {
        try {
            Objects.requireNonNull(outputFile, "outputFile");
            if (outputFile.getParent() != null) {
                Files.createDirectories(outputFile.getParent());
            }

            List<String[]> safeRows = rows != null ? rows : List.of();
            com.group3.ems.utils.CsvExportUtil.writeCsv(outputFile, safeRows);

            int rowCount = Math.max(0, safeRows.size() - 1); // assume header row present
            auditLogService.logAction(
                    actorPersonId,
                    AuditActions.EXPORT_REPORT,
                    "REPORT",
                    null,
                    AuditDetailsBuilder.forExport(reportType != null ? reportType : "REPORT", filters != null ? filters : Map.of(), rowCount)
            );
            return outputFile;
        } catch (Exception e) {
            throw new RuntimeException("Could not export report", e);
        }
    }

    public List<AuditLog> getAllAuditLogs() {
        // Use repository-level filters to keep queries fast and filterable
        return auditLogService.findByFilters(new com.group3.ems.repositories.AuditLogRepository.AuditLogFilter(
                null, null, null, null, null, null
        ), 1000, 0);
    }

    public List<AuditLog> getAuditLogsByActor(long personId) {
        return auditLogService.findByFilters(new com.group3.ems.repositories.AuditLogRepository.AuditLogFilter(
                personId, null, null, null, null, null
        ), 1000, 0);
    }

    public List<AuditLog> getAuditLogsByDateRange(LocalDateTime from, LocalDateTime to) {
        return auditLogService.findByFilters(new com.group3.ems.repositories.AuditLogRepository.AuditLogFilter(
                null, null, null, null, from, to
        ), 1000, 0);
    }

    public SystemOverviewMetrics getOverviewMetrics() {
        // Count persons by role - single query with GROUP BY
        Map<Role, Long> personsByRole = personRepository.countByRoleExcludingVisitor();
        long totalUsers = personsByRole.values().stream().mapToLong(Long::longValue).sum();
        long attendeesCount = personsByRole.getOrDefault(Role.ATTENDEE, 0L);
        long presentersCount = personsByRole.getOrDefault(Role.PRESENTER, 0L);
        long eventAdminsCount = personsByRole.getOrDefault(Role.EVENT_ADMIN, 0L);
        long systemAdminsCount = personsByRole.getOrDefault(Role.SYSTEM_ADMIN, 0L);
        long totalSessions = sessionRepository.countAll();
        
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
                totalSessions,
                totalEvents, scheduledEvents, ongoingEvents, completedEvents, cancelledEvents,
                totalTickets, activeTickets, usedTickets, cancelledTickets
        );
    }

    public Map<EventStatus, Long> getEventCountByStatus() {
        return eventRepository.countByStatus();
    }

    public Map<Role, Long> getUserCountByRole() {
        // Reuse existing optimized group-by query (excludes VISITOR)
        return personRepository.countByRoleExcludingVisitor();
    }

    public GlobalReportResult generateGlobalReport(GlobalReportType reportType,
                                                   LocalDate fromDate,
                                                   LocalDate toDate,
                                                   Map<String, Object> optionalFilters) {
        GlobalReportType type = Objects.requireNonNull(reportType, "reportType");
        DateRange range = normalizeRange(fromDate, toDate);

        return switch (type) {
            case SYSTEM_OVERVIEW_SUMMARY -> buildSystemOverviewSummary(range, optionalFilters);
            case EVENT_PERFORMANCE -> buildEventPerformance(range, optionalFilters);
            case TICKET_DISTRIBUTION -> buildTicketDistribution(range, optionalFilters);
            case USER_ANALYTICS -> buildUserAnalytics(range, optionalFilters);
            case AUDIT_SUMMARY -> buildAuditSummary(range, optionalFilters);
        };
    }

    private GlobalReportResult buildSystemOverviewSummary(DateRange range, Map<String, Object> filters) {
        Map<Role, Long> usersByRole = personRepository.countByRoleExcludingVisitor();
        Map<EventStatus, Long> eventsByStatus = eventRepository.countByStatus(range.from(), range.to());
        Map<EventType, Long> eventsByType = eventRepository.countByType(range.from(), range.to());
        Map<SessionStatus, Long> sessionsByStatus = sessionRepository.countByStatus(range.from(), range.to());

        List<TicketRepository.CountByStatusRow> ticketsByStatusRows = ticketRepository.countByStatus(range.from(), range.to(), null);
        List<TicketRepository.CountByTypeRow> ticketsByTypeRows = ticketRepository.countByType(range.from(), range.to(), null);

        long totalUsers = usersByRole.values().stream().mapToLong(Long::longValue).sum();
        long totalEvents = eventsByStatus.values().stream().mapToLong(Long::longValue).sum();
        long totalSessions = sessionsByStatus.values().stream().mapToLong(Long::longValue).sum();
        long totalTickets = ticketsByStatusRows.stream().mapToLong(TicketRepository.CountByStatusRow::count).sum();

        GlobalReportResult.ChartBlock charts = new GlobalReportResult.ChartBlock(
                "Users by Role",
                usersByRole.entrySet().stream()
                        .map(e -> new GlobalReportResult.PieSlice(e.getKey().name(), e.getValue()))
                        .toList(),
                "Tickets by Status",
                ticketsByStatusRows.stream()
                        .map(r -> new GlobalReportResult.PieSlice(r.status() != null ? r.status().name() : "", r.count()))
                        .toList(),
                "Events by Status",
                eventsByStatus.entrySet().stream()
                        .map(e -> new GlobalReportResult.CategoryValue(e.getKey().name(), e.getValue()))
                        .toList(),
                null,
                List.of()
        );

        java.util.ArrayList<GlobalReportResult.SummaryRow> summary = new java.util.ArrayList<>();
        summary.add(new GlobalReportResult.SummaryRow("Users (Total)", String.valueOf(totalUsers)));
        for (Role r : Role.values()) {
            if (r == Role.VISITOR) continue;
            summary.add(new GlobalReportResult.SummaryRow("Users - " + r.name(), String.valueOf(usersByRole.getOrDefault(r, 0L))));
        }
        summary.add(new GlobalReportResult.SummaryRow("Events (Total)", String.valueOf(totalEvents)));
        for (EventStatus st : EventStatus.values()) {
            summary.add(new GlobalReportResult.SummaryRow("Events - " + st.name(), String.valueOf(eventsByStatus.getOrDefault(st, 0L))));
        }
        for (EventType t : EventType.values()) {
            summary.add(new GlobalReportResult.SummaryRow("Events (Type) - " + t.name(), String.valueOf(eventsByType.getOrDefault(t, 0L))));
        }
        summary.add(new GlobalReportResult.SummaryRow("Sessions (Total)", String.valueOf(totalSessions)));
        for (SessionStatus st : SessionStatus.values()) {
            summary.add(new GlobalReportResult.SummaryRow("Sessions - " + st.name(), String.valueOf(sessionsByStatus.getOrDefault(st, 0L))));
        }
        summary.add(new GlobalReportResult.SummaryRow("Tickets (Total)", String.valueOf(totalTickets)));
        for (TicketRepository.CountByStatusRow r : ticketsByStatusRows) {
            String label = r.status() != null ? r.status().name() : "";
            summary.add(new GlobalReportResult.SummaryRow("Tickets - " + label, String.valueOf(r.count())));
        }
        for (TicketRepository.CountByTypeRow r : ticketsByTypeRows) {
            String label = r.type() != null ? r.type().name() : "";
            summary.add(new GlobalReportResult.SummaryRow("Tickets (Type) - " + label, String.valueOf(r.count())));
        }

        List<Map<String, Object>> detailRows = summary.stream()
                .map(s -> Map.<String, Object>of("metric", s.metric(), "value", s.value()))
                .toList();

        return new GlobalReportResult(
                GlobalReportType.SYSTEM_OVERVIEW_SUMMARY,
                "System Overview Summary",
                range.from(),
                range.to(),
                List.of(
                        new GlobalReportResult.KpiItem("Total Users", String.valueOf(totalUsers)),
                        new GlobalReportResult.KpiItem("Total Events", String.valueOf(totalEvents)),
                        new GlobalReportResult.KpiItem("Total Sessions", String.valueOf(totalSessions)),
                        new GlobalReportResult.KpiItem("Total Tickets", String.valueOf(totalTickets))
                ),
                summary,
                charts,
                List.of(
                        new GlobalReportResult.ColumnSpec("metric", "Metric"),
                        new GlobalReportResult.ColumnSpec("value", "Value")
                ),
                detailRows
        );
    }

    private GlobalReportResult buildEventPerformance(DateRange range, Map<String, Object> filters) {
        Map<EventStatus, Long> eventsByStatus = eventRepository.countByStatus(range.from(), range.to());
        Map<EventType, Long> eventsByType = eventRepository.countByType(range.from(), range.to());
        List<EventRepository.EventPerformanceRow> top = eventRepository.findEventPerformance(range.from(), range.to(), 10);

        long totalAttendance = top.stream().mapToLong(EventRepository.EventPerformanceRow::attendanceCount).sum();
        long totalCapacity = top.stream().mapToLong(EventRepository.EventPerformanceRow::totalCapacity).sum();
        double occ = totalCapacity > 0 ? ((double) totalAttendance / (double) totalCapacity) * 100.0 : 0.0;

        GlobalReportResult.ChartBlock charts = new GlobalReportResult.ChartBlock(
                "Events by Status",
                eventsByStatus.entrySet().stream()
                        .map(e -> new GlobalReportResult.PieSlice(e.getKey().name(), e.getValue()))
                        .toList(),
                "Events by Type",
                eventsByType.entrySet().stream()
                        .map(e -> new GlobalReportResult.PieSlice(e.getKey().name(), e.getValue()))
                        .toList(),
                "Top Events by Attendance",
                top.stream()
                        .map(r -> new GlobalReportResult.CategoryValue(r.eventName() != null ? r.eventName() : "", r.attendanceCount()))
                        .toList(),
                null,
                List.of()
        );

        List<Map<String, Object>> detailRows = top.stream().map(r -> {
            long cap = r.totalCapacity();
            long att = r.attendanceCount();
            double occupancy = cap > 0 ? ((double) att / (double) cap) * 100.0 : 0.0;
            return Map.<String, Object>of(
                    "eventName", r.eventName(),
                    "eventType", r.eventType() != null ? r.eventType().name() : "",
                    "status", r.status() != null ? r.status().name() : "",
                    "attendance", att,
                    "capacity", cap,
                    "occupancyPercent", String.format("%.2f", occupancy)
            );
        }).toList();

        java.util.ArrayList<GlobalReportResult.SummaryRow> summary = new java.util.ArrayList<>();
        summary.add(new GlobalReportResult.SummaryRow("Top events shown", String.valueOf(top.size())));
        summary.add(new GlobalReportResult.SummaryRow("Total attendance (top events)", String.valueOf(totalAttendance)));
        summary.add(new GlobalReportResult.SummaryRow("Avg occupancy% (top events)", String.format("%.2f%%", occ)));

        return new GlobalReportResult(
                GlobalReportType.EVENT_PERFORMANCE,
                "Event Performance",
                range.from(),
                range.to(),
                List.of(
                        new GlobalReportResult.KpiItem("Top Events", String.valueOf(top.size())),
                        new GlobalReportResult.KpiItem("Attendance (Top)", String.valueOf(totalAttendance)),
                        new GlobalReportResult.KpiItem("Avg Occupancy", String.format("%.2f%%", occ))
                ),
                summary,
                charts,
                List.of(
                        new GlobalReportResult.ColumnSpec("eventName", "Event"),
                        new GlobalReportResult.ColumnSpec("eventType", "Type"),
                        new GlobalReportResult.ColumnSpec("status", "Status"),
                        new GlobalReportResult.ColumnSpec("attendance", "Attendance"),
                        new GlobalReportResult.ColumnSpec("capacity", "Capacity"),
                        new GlobalReportResult.ColumnSpec("occupancyPercent", "Occupancy %")
                ),
                detailRows
        );
    }

    private GlobalReportResult buildTicketDistribution(DateRange range, Map<String, Object> filters) {
        List<TicketRepository.CountByStatusRow> byStatus = ticketRepository.countByStatus(range.from(), range.to(), null);
        List<TicketRepository.CountByTypeRow> byType = ticketRepository.countByType(range.from(), range.to(), null);
        List<TicketRepository.RegistrationsPerDayRow> trend = ticketRepository.countRegistrationsPerDay(range.from(), range.to(), null);

        long totalTickets = byStatus.stream().mapToLong(TicketRepository.CountByStatusRow::count).sum();
        long active = byStatus.stream().filter(r -> r.status() == TicketStatus.ACTIVE).mapToLong(TicketRepository.CountByStatusRow::count).sum();
        long used = byStatus.stream().filter(r -> r.status() == TicketStatus.USED).mapToLong(TicketRepository.CountByStatusRow::count).sum();
        long cancelled = byStatus.stream().filter(r -> r.status() == TicketStatus.CANCELLED).mapToLong(TicketRepository.CountByStatusRow::count).sum();

        GlobalReportResult.ChartBlock charts = new GlobalReportResult.ChartBlock(
                "Tickets by Status",
                byStatus.stream().map(r -> new GlobalReportResult.PieSlice(r.status() != null ? r.status().name() : "", r.count())).toList(),
                "Tickets by Type",
                byType.stream().map(r -> new GlobalReportResult.PieSlice(r.type() != null ? r.type().name() : "", r.count())).toList(),
                "Tickets by Type",
                byType.stream().map(r -> new GlobalReportResult.CategoryValue(r.type() != null ? r.type().name() : "", r.count())).toList(),
                "Ticket Trend (Created per Day)",
                trend.stream().map(r -> new GlobalReportResult.TrendPoint(r.day(), r.registrations())).toList()
        );

        java.util.ArrayList<Map<String, Object>> details = new java.util.ArrayList<>();
        for (TicketRepository.CountByStatusRow r : byStatus) {
            details.add(Map.of("dimension", "Status", "name", r.status() != null ? r.status().name() : "", "count", r.count()));
        }
        for (TicketRepository.CountByTypeRow r : byType) {
            details.add(Map.of("dimension", "Type", "name", r.type() != null ? r.type().name() : "", "count", r.count()));
        }
        if (details.isEmpty()) {
            details.add(Map.of("dimension", "No data", "name", "", "count", 0));
        }

        return new GlobalReportResult(
                GlobalReportType.TICKET_DISTRIBUTION,
                "Ticket Distribution",
                range.from(),
                range.to(),
                List.of(
                        new GlobalReportResult.KpiItem("Total Tickets", String.valueOf(totalTickets)),
                        new GlobalReportResult.KpiItem("Active", String.valueOf(active)),
                        new GlobalReportResult.KpiItem("Used", String.valueOf(used)),
                        new GlobalReportResult.KpiItem("Cancelled", String.valueOf(cancelled))
                ),
                List.of(
                        new GlobalReportResult.SummaryRow("Total Tickets", String.valueOf(totalTickets)),
                        new GlobalReportResult.SummaryRow("Active", String.valueOf(active)),
                        new GlobalReportResult.SummaryRow("Used", String.valueOf(used)),
                        new GlobalReportResult.SummaryRow("Cancelled", String.valueOf(cancelled))
                ),
                charts,
                List.of(
                        new GlobalReportResult.ColumnSpec("dimension", "Dimension"),
                        new GlobalReportResult.ColumnSpec("name", "Name"),
                        new GlobalReportResult.ColumnSpec("count", "Count")
                ),
                details
        );
    }

    private GlobalReportResult buildUserAnalytics(DateRange range, Map<String, Object> filters) {
        Map<Role, Long> usersByRole = personRepository.countByRoleExcludingVisitor();
        List<PersonRepository.TopAttendeeRow> topAttendees = personRepository.findTopAttendeesByTicketCount(range.from(), range.to(), 10);

        long totalUsers = usersByRole.values().stream().mapToLong(Long::longValue).sum();
        long attendees = usersByRole.getOrDefault(Role.ATTENDEE, 0L);

        GlobalReportResult.ChartBlock charts = new GlobalReportResult.ChartBlock(
                "Users by Role",
                usersByRole.entrySet().stream().map(e -> new GlobalReportResult.PieSlice(e.getKey().name(), e.getValue())).toList(),
                null,
                List.of(),
                "Top Attendees by Tickets",
                topAttendees.stream()
                        .map(r -> new GlobalReportResult.CategoryValue(
                                (r.fullName() != null && !r.fullName().isBlank()) ? r.fullName() : (r.username() != null ? r.username() : String.valueOf(r.personId())),
                                r.ticketCount()
                        ))
                        .toList(),
                null,
                List.of()
        );

        List<Map<String, Object>> detailRows = topAttendees.stream().map(r -> Map.<String, Object>of(
                "personId", r.personId(),
                "fullName", r.fullName() != null ? r.fullName() : "",
                "username", r.username() != null ? r.username() : "",
                "email", r.email() != null ? r.email() : "",
                "ticketCount", r.ticketCount()
        )).toList();

        return new GlobalReportResult(
                GlobalReportType.USER_ANALYTICS,
                "User Analytics",
                range.from(),
                range.to(),
                List.of(
                        new GlobalReportResult.KpiItem("Total Users", String.valueOf(totalUsers)),
                        new GlobalReportResult.KpiItem("Attendees", String.valueOf(attendees)),
                        new GlobalReportResult.KpiItem("Top Attendees", String.valueOf(topAttendees.size()))
                ),
                List.of(
                        new GlobalReportResult.SummaryRow("Total Users", String.valueOf(totalUsers)),
                        new GlobalReportResult.SummaryRow("Attendees", String.valueOf(attendees)),
                        new GlobalReportResult.SummaryRow("Top Attendees (shown)", String.valueOf(topAttendees.size()))
                ),
                charts,
                List.of(
                        new GlobalReportResult.ColumnSpec("personId", "Person ID"),
                        new GlobalReportResult.ColumnSpec("fullName", "Full Name"),
                        new GlobalReportResult.ColumnSpec("username", "Username"),
                        new GlobalReportResult.ColumnSpec("email", "Email"),
                        new GlobalReportResult.ColumnSpec("ticketCount", "Tickets")
                ),
                detailRows
        );
    }

    private GlobalReportResult buildAuditSummary(DateRange range, Map<String, Object> filters) {
        LocalDateTime from = range.from() != null ? range.from().atStartOfDay() : null;
        LocalDateTime to = range.to() != null ? range.to().plusDays(1).atStartOfDay().minusNanos(1) : null;

        List<com.group3.ems.repositories.AuditLogRepository.CountByStringRow> byAction = auditLogService.countByActionType(from, to, 20);
        List<com.group3.ems.repositories.AuditLogRepository.CountByStringRow> byEntity = auditLogService.countByEntityType(from, to, 20);
        List<com.group3.ems.repositories.AuditLogRepository.TopActorRow> topActors = auditLogService.findTopActors(from, to, 10);

        long totalActions = byAction.stream().mapToLong(com.group3.ems.repositories.AuditLogRepository.CountByStringRow::count).sum();

        // Resolve actor names (bounded to top 10)
        List<Long> actorIds = topActors.stream()
                .map(com.group3.ems.repositories.AuditLogRepository.TopActorRow::actorPersonId)
                .filter(java.util.Objects::nonNull)
                .toList();
        Map<Long, String> names = resolvePersonDisplayNamesByIds(actorIds);

        GlobalReportResult.ChartBlock charts = new GlobalReportResult.ChartBlock(
                "Actions by Type",
                byAction.stream().map(r -> new GlobalReportResult.PieSlice(r.key() != null ? r.key() : "", r.count())).toList(),
                "Actions by Entity",
                byEntity.stream().map(r -> new GlobalReportResult.PieSlice(r.key() != null ? r.key() : "", r.count())).toList(),
                "Top Actors (by Log Count)",
                topActors.stream().map(r -> new GlobalReportResult.CategoryValue(
                        names.getOrDefault(r.actorPersonId(), r.actorPersonId() != null ? ("ID " + r.actorPersonId()) : "Unknown"),
                        r.count()
                )).toList(),
                null,
                List.of()
        );

        java.util.ArrayList<Map<String, Object>> detailRows = new java.util.ArrayList<>();
        for (com.group3.ems.repositories.AuditLogRepository.CountByStringRow r : byAction) {
            detailRows.add(Map.of("dimension", "ActionType", "name", r.key(), "count", r.count()));
        }
        for (com.group3.ems.repositories.AuditLogRepository.CountByStringRow r : byEntity) {
            detailRows.add(Map.of("dimension", "EntityType", "name", r.key(), "count", r.count()));
        }
        for (com.group3.ems.repositories.AuditLogRepository.TopActorRow r : topActors) {
            String label = names.getOrDefault(r.actorPersonId(), r.actorPersonId() != null ? ("ID " + r.actorPersonId()) : "Unknown");
            detailRows.add(Map.of("dimension", "Actor", "name", label, "count", r.count()));
        }

        return new GlobalReportResult(
                GlobalReportType.AUDIT_SUMMARY,
                "System Activity (Audit Summary)",
                range.from(),
                range.to(),
                List.of(
                        new GlobalReportResult.KpiItem("Total Actions", String.valueOf(totalActions)),
                        new GlobalReportResult.KpiItem("Action Types", String.valueOf(byAction.size())),
                        new GlobalReportResult.KpiItem("Top Actors", String.valueOf(topActors.size()))
                ),
                List.of(
                        new GlobalReportResult.SummaryRow("Total Actions", String.valueOf(totalActions)),
                        new GlobalReportResult.SummaryRow("Action types (unique)", String.valueOf(byAction.size())),
                        new GlobalReportResult.SummaryRow("Entity types (unique)", String.valueOf(byEntity.size()))
                ),
                charts,
                List.of(
                        new GlobalReportResult.ColumnSpec("dimension", "Dimension"),
                        new GlobalReportResult.ColumnSpec("name", "Name"),
                        new GlobalReportResult.ColumnSpec("count", "Count")
                ),
                detailRows
        );
    }

    private record DateRange(LocalDate from, LocalDate to) {
    }

    private DateRange normalizeRange(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            // allow open-ended ranges; keep as-is
            return new DateRange(from, to);
        }
        if (from.isAfter(to)) {
            return new DateRange(to, from);
        }
        return new DateRange(from, to);
    }

    // ===== Batch name resolution for Audit UI (no heavy joins inside audit queries) =====
    public Map<Long, String> resolvePersonDisplayNamesByIds(List<Long> personIds) {
        List<Person> people = personRepository.findByIds(personIds);
        Map<Long, String> out = new java.util.HashMap<>();
        for (Person p : people) {
            String name = p.getFullName();
            if (name == null || name.isBlank()) {
                name = p.getUsername() != null ? p.getUsername() : "";
            }
            out.put(p.getId(), name);
        }
        return out;
    }

    public Map<Long, String> resolveEventNamesByIds(List<Long> eventIds) {
        List<Event> events = eventRepository.findByIds(eventIds);
        Map<Long, String> out = new java.util.HashMap<>();
        for (Event e : events) {
            out.put(e.getId(), e.getName() != null ? e.getName() : "");
        }
        return out;
    }

    public Map<Long, String> resolveSessionTitlesByIds(List<Long> sessionIds) {
        List<Session> sessions = sessionRepository.findByIds(sessionIds);
        Map<Long, String> out = new java.util.HashMap<>();
        for (Session s : sessions) {
            out.put(s.getId(), s.getTitle() != null ? s.getTitle() : "");
        }
        return out;
    }

    public List<Long> searchPersonIdsByKeyword(String keyword, int limit) {
        return personRepository.searchPersonIdsByKeyword(keyword, limit);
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
        auditLogService.logAction(
                adminPersonId,
                AuditActions.PERSON_ROLE_CHANGED,
                "PERSON",
                personId,
                AuditDetailsBuilder.forUpdate(
                        List.of("role"),
                        Map.of("role", oldRole != null ? oldRole.name() : null),
                        Map.of("role", newRole.name()),
                        null
                )
        );
    }

    public List<AuditLog> getRecentAuditLogs(int limit) {
        return auditLogService.findLatest(limit, 0);
    }

    public List<AuditLog> getRecentAuditLogsForUser(long personId, int limit) {
        return auditLogService.findByFilters(new com.group3.ems.repositories.AuditLogRepository.AuditLogFilter(
                personId, null, null, null, null, null
        ), limit, 0);
    }

    public List<AuditLog> getAuditLogsByFilter(com.group3.ems.repositories.AuditLogRepository.AuditLogFilter filter,
                                               int limit,
                                               int offset) {
        return auditLogService.findByFilters(filter, limit, offset);
    }

    public record SystemStatsReport(
            int totalEvents,
            int totalSessions,
            Map<Role, Long> usersPerRole,
            Map<TicketStatus, Integer> ticketsByStatus
    ) {
    }

    private String safe(String s) {
        return s == null ? "" : s.replace("\"", "\\\"");
    }
}


