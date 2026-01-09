package com.group3.ems.controllers;

/**
 * @author group3
 */

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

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
import com.group3.ems.services.SystemAdminService;
import com.group3.ems.view_models.ReportViewModel;
import com.group3.ems.view_models.SystemOverviewMetrics;
import com.group3.ems.view_models.UserProfileViewModel;
import com.group3.ems.view_models.reports.GlobalReportResult;
import com.group3.ems.view_models.reports.GlobalReportType;

public class SystemAdminController {

    private final SystemAdminService systemAdminService;

    public SystemAdminController(SystemAdminService systemAdminService) {
        this.systemAdminService = Objects.requireNonNull(systemAdminService);
    }

    public List<UserProfileViewModel> loadAllUsers() {
        return systemAdminService.getAllPersons().stream().map(this::toUserVm).toList();
    }

    public List<UserProfileViewModel> loadUsersByRole(Role role) {
        return systemAdminService.getPersonsByRole(role).stream().map(this::toUserVm).toList();
    }

    public List<Person> findPresenters() {
        return systemAdminService.getPersonsByRole(Role.PRESENTER);
    }

    public UserProfileViewModel createPersonWithRole(PersonForm form, Role role, long adminPersonId) {
        Person p = new Person();
        p.setFullName(form.fullName());
        p.setDob(form.dob());
        p.setEmail(form.email());
        p.setPhone(form.phone());
        p.setUsername(form.username());
        p.setPasswordHash(form.passwordHash());
        Person created = systemAdminService.createPersonWithRole(p, role, adminPersonId);
        return toUserVm(created);
    }

    public void updatePerson(PersonForm form, long adminPersonId) {
        Person p = new Person();
        p.setId(form.personId());
        p.setFullName(form.fullName());
        p.setDob(form.dob());
        p.setEmail(form.email());
        p.setPhone(form.phone());
        p.setUsername(form.username());
        p.setPasswordHash(form.passwordHash());
        p.setRole(form.role());
        systemAdminService.updatePerson(p, adminPersonId);
    }

    public void deletePerson(long personId, long adminPersonId) {
        systemAdminService.deletePerson(personId, adminPersonId);
    }

    public ReportViewModel getSystemStats() {
        SystemAdminService.SystemStatsReport r = systemAdminService.generateSystemStats();
        String summary = "Total events: " + r.totalEvents()
                + "\nTotal sessions: " + r.totalSessions()
                + "\nUsers per role: " + r.usersPerRole()
                + "\nTickets by status: " + r.ticketsByStatus();
        return new ReportViewModel("System Stats", summary);
    }

    public Path exportSystemStatsToCsv(Path outputDir) {
        return systemAdminService.exportSystemStatsToCsv(outputDir);
    }

    public List<AuditLog> loadAllAuditLogs() {
        return systemAdminService.getAllAuditLogs();
    }

    public List<AuditLog> loadAuditLogsByActor(long personId) {
        return systemAdminService.getAuditLogsByActor(personId);
    }

    public List<AuditLog> loadAuditLogsByDateRange(LocalDateTime from, LocalDateTime to) {
        return systemAdminService.getAuditLogsByDateRange(from, to);
    }

    public SystemOverviewMetrics getOverviewMetrics() {
        return systemAdminService.getOverviewMetrics();
    }

    public java.util.Map<EventStatus, Long> getEventCountByStatus() {
        return systemAdminService.getEventCountByStatus();
    }

    public java.util.Map<Role, Long> getUserCountByRole() {
        return systemAdminService.getUserCountByRole();
    }

    public void changeUserRole(long personId, Role newRole, long adminPersonId) {
        systemAdminService.changeUserRole(personId, newRole, adminPersonId);
    }

    public List<AuditLog> findAuditLogs(AuditLogRepository.AuditLogFilter filter, int limit, int offset) {
        return systemAdminService.getAuditLogsByFilter(filter, limit, offset);
    }

    public List<AuditLog> findLatestAuditLogs(int limit, int offset) {
        return systemAdminService.getAuditLogsByFilter(new AuditLogRepository.AuditLogFilter(
                null, null, null, null, null, null
        ), limit, offset);
    }

    public java.nio.file.Path exportAuditLogsToCsv(List<AuditLog> logs,
                                                   java.nio.file.Path outputFile,
                                                   Long actorPersonId,
                                                   java.util.Map<String, Object> filters) {
        return systemAdminService.exportAuditLogsToCsv(logs, outputFile, actorPersonId, filters);
    }

    public List<Long> searchPersonIdsByKeyword(String keyword, int limit) {
        return systemAdminService.searchPersonIdsByKeyword(keyword, limit);
    }

    public java.util.Map<Long, String> resolvePersonDisplayNamesByIds(List<Long> ids) {
        return systemAdminService.resolvePersonDisplayNamesByIds(ids);
    }

    public java.util.Map<Long, String> resolveEventNamesByIds(List<Long> ids) {
        return systemAdminService.resolveEventNamesByIds(ids);
    }

    public java.util.Map<Long, String> resolveSessionTitlesByIds(List<Long> ids) {
        return systemAdminService.resolveSessionTitlesByIds(ids);
    }

    public java.nio.file.Path exportReportToCsv(List<String[]> rows,
                                                java.nio.file.Path outputFile,
                                                Long actorPersonId,
                                                String reportType,
                                                java.util.Map<String, Object> filters) {
        return systemAdminService.exportReportToCsv(rows, outputFile, actorPersonId, reportType, filters);
    }


    public GlobalReportResult generateReport(GlobalReportType reportType,
                                            LocalDate fromDate,
                                            LocalDate toDate,
                                            Map<String, Object> optionalFilters) {
        return systemAdminService.generateGlobalReport(reportType, fromDate, toDate, optionalFilters != null ? optionalFilters : Map.of());
    }

    public List<Event> findAllEvents() {
        return systemAdminService.getAllEvents();
    }

    public List<Event> filterEvents(String searchText, EventStatus status, EventType type) {
        return systemAdminService.filterEvents(searchText, status, type);
    }

    public List<Session> findAllSessions() {
        return systemAdminService.getAllSessions();
    }

    public void assignPresenterToSession(long sessionId, long presenterId, long adminPersonId) {
        systemAdminService.assignPresenterToSession(sessionId, presenterId, adminPersonId);
    }

    public void removePresenterFromSession(long sessionId, long presenterId, long adminPersonId) {
        systemAdminService.removePresenterFromSession(sessionId, presenterId, adminPersonId);
    }

    public void uploadEventImage(long eventId, byte[] imageData, String description, boolean setAsPrimary, long adminPersonId) {
        systemAdminService.uploadEventImage(eventId, imageData, description, setAsPrimary, adminPersonId);
    }

    public List<Session> filterSessions(String searchText, Long eventId, SessionStatus status) {
        return systemAdminService.filterSessions(searchText, eventId, status);
    }

    public List<Ticket> findAllTickets() {
        return systemAdminService.getAllTickets();
    }

    public List<Ticket> filterTickets(String searchText, TicketStatus status, TicketType type) {
        return systemAdminService.filterTickets(searchText, status, type);
    }

    public List<Schedule> findAllSchedules() {
        return systemAdminService.getAllSchedules();
    }

    public List<Schedule> filterSchedules(String searchText) {
        return systemAdminService.filterSchedules(searchText);
    }

    public List<Person> findAllPersons() {
        return systemAdminService.getAllPersons();
    }

    public List<Person> filterPersons(String searchText, Role role) {
        return systemAdminService.filterPersons(searchText, role);
    }

    public Optional<Person> getPersonById(long personId) {
        return systemAdminService.getPersonById(personId);
    }

    // ===== Event CRUD =====
    public Event createEvent(Event event, long adminPersonId) {
        return systemAdminService.createEvent(event, adminPersonId);
    }

    public void updateEvent(Event event, long adminPersonId) {
        systemAdminService.updateEvent(event, adminPersonId);
    }

    public void deleteEvent(long eventId, long adminPersonId) {
        systemAdminService.deleteEvent(eventId, adminPersonId);
    }

    public Optional<Event> getEventById(long eventId) {
        return systemAdminService.getEventById(eventId);
    }

    // ===== Session CRUD =====
    public Session createSession(Session session, long adminPersonId) {
        return systemAdminService.createSession(session, adminPersonId);
    }

    public void updateSession(Session session, long adminPersonId) {
        systemAdminService.updateSession(session, adminPersonId);
    }

    public void deleteSession(long sessionId, long adminPersonId) {
        systemAdminService.deleteSession(sessionId, adminPersonId);
    }

    public Optional<Session> getSessionById(long sessionId) {
        return systemAdminService.getSessionById(sessionId);
    }

    // ===== Ticket CRUD =====
    public Ticket createTicket(Ticket ticket, long adminPersonId) {
        return systemAdminService.createTicket(ticket, adminPersonId);
    }

    public void updateTicketStatus(long ticketId, TicketStatus status, long adminPersonId) {
        systemAdminService.updateTicketStatus(ticketId, status, adminPersonId);
    }

    public void deleteTicket(long ticketId, long adminPersonId) {
        systemAdminService.deleteTicket(ticketId, adminPersonId);
    }

    public Optional<Ticket> getTicketById(long ticketId) {
        return systemAdminService.getTicketById(ticketId);
    }

    // ===== Schedule CRUD =====
    public Schedule createSchedule(Schedule schedule, long adminPersonId) {
        return systemAdminService.createSchedule(schedule, adminPersonId);
    }

    public void updateSchedule(Schedule schedule, long adminPersonId) {
        systemAdminService.updateSchedule(schedule, adminPersonId);
    }

    public void deleteSchedule(long scheduleId, long adminPersonId) {
        systemAdminService.deleteSchedule(scheduleId, adminPersonId);
    }

    public Optional<Schedule> getScheduleById(long scheduleId) {
        return systemAdminService.getScheduleById(scheduleId);
    }

    public List<AuditLog> getRecentAuditLogs(int limit) {
        return systemAdminService.getRecentAuditLogs(limit);
    }

    public List<AuditLog> getRecentAuditLogsForUser(long personId, int limit) {
        return systemAdminService.getRecentAuditLogsForUser(personId, limit);
    }

    public record PersonForm(
            long personId,
            String fullName,
            java.time.LocalDate dob,
            String email,
            String phone,
            String username,
            String passwordHash,
            Role role
    ) {
    }

    private UserProfileViewModel toUserVm(Person p) {
        return new UserProfileViewModel(
                p.getId(),
                p.getFullName() != null ? p.getFullName() : "",
                p.getRole(),
                p.getEmail()
        );
    }
}

