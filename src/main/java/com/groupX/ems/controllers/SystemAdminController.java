package com.groupX.ems.controllers;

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
import com.groupX.ems.services.SystemAdminService;
import com.groupX.ems.view_models.ReportViewModel;
import com.groupX.ems.view_models.SystemOverviewMetrics;
import com.groupX.ems.view_models.UserProfileViewModel;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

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

    public void changeUserRole(long personId, Role newRole, long adminPersonId) {
        systemAdminService.changeUserRole(personId, newRole, adminPersonId);
    }

    public List<AuditLog> findAuditLogs(SystemAdminService.AuditLogFilter filter) {
        return systemAdminService.getAuditLogsByFilter(filter);
    }

    public List<Event> findAllEvents() {
        return systemAdminService.getAllEvents();
    }

    public List<Session> findAllSessions() {
        return systemAdminService.getAllSessions();
    }

    public List<Ticket> findAllTickets() {
        return systemAdminService.getAllTickets();
    }

    public List<Schedule> findAllSchedules() {
        return systemAdminService.getAllSchedules();
    }

    public List<Person> findAllPersons() {
        return systemAdminService.getAllPersons();
    }

    public Optional<Person> getPersonById(long personId) {
        return systemAdminService.getPersonById(personId);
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

