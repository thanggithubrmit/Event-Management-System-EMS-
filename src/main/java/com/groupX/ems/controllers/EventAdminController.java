package com.groupX.ems.controllers;

/**
 * @author 13
 */

import com.groupX.ems.models.Event;
import com.groupX.ems.models.Session;
import com.groupX.ems.models.Ticket;
import com.groupX.ems.models.enums.TicketStatus;
import com.groupX.ems.models.enums.TicketType;
import com.groupX.ems.services.EventAdminService;
import com.groupX.ems.view_models.EventViewModel;
import com.groupX.ems.view_models.ReportViewModel;
import com.groupX.ems.view_models.SessionViewModel;
import com.groupX.ems.view_models.TicketViewModel;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public class EventAdminController {

    private final EventAdminService eventAdminService;

    public EventAdminController(EventAdminService eventAdminService) {
        this.eventAdminService = Objects.requireNonNull(eventAdminService);
    }

    public List<EventViewModel> loadAllEventsForAdmin() {
        return eventAdminService.getAllEventsForAdmin().stream()
                .map(this::toEventVm)
                .toList();
    }

    public EventViewModel createOrUpdateEvent(EventForm form, long adminPersonId) {
        Event e = new Event();
        e.setId(form.id());
        e.setName(form.name());
        e.setType(form.type());
        e.setDescription(form.description());
        e.setStartDate(form.startDate());
        e.setEndDate(form.endDate());
        e.setLocation(form.location());
        e.setStatus(form.status());
        e.setCapacity(form.capacity());
        if (e.getId() <= 0) {
            e = eventAdminService.createEvent(e, adminPersonId);
        } else {
            eventAdminService.updateEvent(e, adminPersonId);
        }
        return toEventVm(e);
    }

    public void deleteEvent(long eventId, long adminPersonId) {
        eventAdminService.deleteEvent(eventId, adminPersonId);
    }

    public List<SessionViewModel> loadSessionsForEvent(long eventId) {
        return eventAdminService.getSessionsForEvent(eventId).stream()
                .map(this::toSessionVm)
                .toList();
    }

    public SessionViewModel createOrUpdateSession(SessionForm form, long adminPersonId) {
        Session s = new Session();
        s.setId(form.id());
        s.setEventId(form.eventId());
        s.setTitle(form.title());
        s.setDescription(form.description());
        s.setStartTime(form.startTime());
        s.setEndTime(form.endTime());
        s.setVenue(form.venue());
        s.setCapacity(form.capacity());
        s.setStatus(form.status());
        s.setMaterialsNote(form.materialsNote());

        if (s.getId() <= 0) {
            s = eventAdminService.createSession(s, adminPersonId);
        } else {
            eventAdminService.updateSession(s, adminPersonId);
        }
        return toSessionVm(s);
    }

    public void deleteSession(long sessionId, long adminPersonId) {
        eventAdminService.deleteSession(sessionId, adminPersonId);
    }

    public void assignPresenter(long sessionId, long presenterId, long adminPersonId) {
        eventAdminService.assignPresenterToSession(sessionId, presenterId, adminPersonId);
    }

    public void updateSessionSchedule(long sessionId, LocalDateTime start, LocalDateTime end, String venue, int capacity, long adminPersonId) {
        eventAdminService.updateSessionSchedule(sessionId, start, end, venue, capacity, adminPersonId);
    }

    public int generateTicketsForEvent(long eventId, TicketType type, BigDecimal price, long adminPersonId) {
        return eventAdminService.generateTicketsForEvent(eventId, type, price, adminPersonId);
    }

    public List<TicketViewModel> loadTicketsForEvent(long eventId) {
        return eventAdminService.getTicketsForEvent(eventId).stream()
                .map(this::toTicketVm)
                .toList();
    }

    public List<TicketViewModel> loadTicketsForSession(long sessionId) {
        return eventAdminService.getTicketsForSession(sessionId).stream()
                .map(this::toTicketVm)
                .toList();
    }

    public void updateTicketStatus(long ticketId, TicketStatus status, long adminPersonId) {
        eventAdminService.updateTicketStatus(ticketId, status, adminPersonId);
    }

    public ReportViewModel getEventReport(long eventId) {
        EventAdminService.EventReport r = eventAdminService.generateEventReport(eventId);
        String summary = "Total attendees: " + r.totalAttendees()
                + "\nTotal tickets: " + r.totalTickets()
                + "\nTickets by status: " + r.ticketsByStatus();
        return new ReportViewModel("Event Report (eventId=" + eventId + ")", summary);
    }

    public Path exportEventReportToCsv(long eventId, Path outputDir) {
        return eventAdminService.exportEventReportToCsv(eventId, outputDir);
    }

    public record EventForm(
            long id,
            String name,
            com.groupX.ems.models.enums.EventType type,
            String description,
            LocalDate startDate,
            LocalDate endDate,
            String location,
            com.groupX.ems.models.enums.EventStatus status,
            Integer capacity
    ) {
    }

    public record SessionForm(
            long id,
            long eventId,
            String title,
            String description,
            LocalDateTime startTime,
            LocalDateTime endTime,
            String venue,
            int capacity,
            com.groupX.ems.models.enums.SessionStatus status,
            String materialsNote
    ) {
    }

    private EventViewModel toEventVm(Event e) {
        String dateRange = (e.getStartDate() != null && e.getEndDate() != null)
                ? e.getStartDate() + " - " + e.getEndDate()
                : "";
        return new EventViewModel(
                e.getId(),
                e.getName() != null ? e.getName() : "",
                e.getType() != null ? e.getType().name() : "",
                dateRange,
                e.getLocation() != null ? e.getLocation() : "",
                e.getStatus() != null ? e.getStatus().name() : "",
                ""
        );
    }

    private SessionViewModel toSessionVm(Session s) {
        return new SessionViewModel(s.getId(), s.getTitle(), s.getVenue(), s.getStartTime(), s.getEndTime());
    }

    private TicketViewModel toTicketVm(Ticket t) {
        // ticketCode removed from DB/model; keep blank for view model compatibility
        return new TicketViewModel(t.getId(), "", t.getType(), t.getStatus(), t.getPrice());
    }
}

