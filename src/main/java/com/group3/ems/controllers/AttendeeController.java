package com.group3.ems.controllers;

import com.group3.ems.models.Event;
import com.group3.ems.models.Session;
import com.group3.ems.models.Ticket;
import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.models.enums.TicketType;
import com.group3.ems.models.filters.TicketFilter;
import com.group3.ems.services.AttendeeService;
import com.group3.ems.services.EventService;
import com.group3.ems.services.SessionService;
import com.group3.ems.services.TicketService;
import com.group3.ems.view_models.EventViewModel;
import com.group3.ems.view_models.SessionViewModel;
import com.group3.ems.view_models.TicketViewModel;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * @author group3
 */
public class AttendeeController {

    private final SessionService sessionService;
    private final TicketService ticketService;
    private final AttendeeService attendeeService;
    private final EventService eventService;

    public AttendeeController(SessionService sessionService,
            TicketService ticketService,
            AttendeeService attendeeService,
            EventService eventService) {
        this.sessionService = Objects.requireNonNull(sessionService);
        this.ticketService = Objects.requireNonNull(ticketService);
        this.attendeeService = Objects.requireNonNull(attendeeService);
        this.eventService = Objects.requireNonNull(eventService);
    }

    // --- Actions ---

    public void registerForSession(long attendeeId, long sessionId) {
        attendeeService.registerForSession(attendeeId, sessionId, TicketType.STANDARD);
    }

    public void registerForSession(long attendeeId, long sessionId, TicketType ticketType) {
        attendeeService.registerForSession(attendeeId, sessionId, ticketType != null ? ticketType : TicketType.STANDARD);
    }

    public void cancelRegistration(long attendeeId, long sessionId) {
        attendeeService.cancelRegistration(attendeeId, sessionId);
    }

    public void cancelRegistration(long ticketId) {
        attendeeService.cancelRegistration(ticketId);
    }

    public Optional<Ticket> getTicketById(long ticketId) {
        return ticketService.findById(ticketId);
    }

    public Optional<Session> getSessionById(long sessionId) {
        return sessionService.findById(sessionId);
    }

    public Optional<Event> getEventById(long eventId) {
        return eventService.findById(eventId);
    }

    /**
     * Preview the final ticket price for a session and a ticket type.
     * Pricing is centralized in TicketService.
     */
    public BigDecimal previewTicketPrice(long sessionId, TicketType ticketType) {
        Optional<Session> session = sessionService.findById(sessionId);
        if (session.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return ticketService.calculateTicketPrice(session.get(), ticketType != null ? ticketType : TicketType.STANDARD);
    }

    public java.nio.file.Path exportTicketsToCsv(java.nio.file.Path outputFile, java.util.List<String[]> rows, long attendeeId) {
        return attendeeService.exportTicketsToCsv(outputFile, rows, attendeeId);
    }

    public java.nio.file.Path exportScheduleToCsv(java.nio.file.Path outputFile, java.util.List<String[]> rows, long attendeeId) {
        return attendeeService.exportScheduleToCsv(outputFile, rows, attendeeId);
    }

    public List<EventViewModel> getAllEvents() {
        return eventService.getAllPublicEvents().stream()
                .map(this::convertToEventViewModel)
                .collect(Collectors.toList());
    }

    public List<SessionViewModel> getSessionsForEvent(long eventId) {
        return sessionService.findByEventId(eventId).stream()
                .map(this::convertToSessionViewModel)
                .collect(Collectors.toList());
    }

    public List<TicketViewModel> getMyTickets(long attendeeId, TicketType type, TicketStatus status,
            LocalDate sessionDate) {
        TicketFilter filter = new TicketFilter(null, null, null, null);
        List<Ticket> allTickets = ticketService.findTicketsByAttendee(attendeeId, filter);

        return allTickets.stream()
                .filter(t -> (type == null || t.getType() == type))
                .filter(t -> (status == null || t.getStatus() == status))
                .filter(t -> {
                    if (sessionDate == null)
                        return true;
                    Optional<Session> session = sessionService.findById(t.getSessionId());
                    if (session.isPresent()) {
                        LocalDate sDate = session.get().getStartTime().toLocalDate();
                        return sDate.isEqual(sessionDate);
                    }
                    return false;
                })
                .map(this::convertToTicketViewModel)
                .collect(Collectors.toList());
    }

    public List<TicketViewModel> getMyTickets(long attendeeId) {
        return getMyTickets(attendeeId, null, null, null);
    }

    public List<SessionViewModel> getPastSessions(long attendeeId) {
        List<Ticket> allTickets = ticketService.findTicketsByAttendee(attendeeId, null);
        return allTickets.stream()
                .map(t -> sessionService.findById(t.getSessionId()))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .filter(s -> s.getEndTime().isBefore(LocalDateTime.now()))
                .distinct()
                .map(this::convertToSessionViewModel)
                .collect(Collectors.toList());
    }

    // --- Helpers for ViewModel Conversion ---
    private EventViewModel convertToEventViewModel(Event event) {
        String dateRange = event.getStartDate() + " to " + event.getEndDate();
        return new EventViewModel(
                event.getId(),
                event.getName(),
                event.getType().name(),
                dateRange,
                event.getLocation(),
                event.getStatus().name(),
                "");
    }

    private SessionViewModel convertToSessionViewModel(Session session) {
        String eventName = "";
        try {
            Optional<Event> event = eventService.findById(session.getEventId());
            if (event.isPresent()) {
                eventName = event.get().getName();
            }
        } catch (Exception e) {
        }

        return new SessionViewModel(
                session.getId(),
                session.getTitle(),
                session.getVenue(),
                session.getStartTime(),
                session.getEndTime(),
                eventName);
    }

    private TicketViewModel convertToTicketViewModel(Ticket ticket) {
        String code = "TICKET-" + ticket.getId();
        if (ticket.getQrCode() != null && ticket.getQrCode().getCodeString() != null) {
            code = ticket.getQrCode().getCodeString();
        }
        String sessionTitle = "Unknown Session";
        LocalDateTime startTime = null;
        LocalDateTime endTime = null;
        try {
            Optional<Session> sessionOpt = sessionService.findById(ticket.getSessionId());
            if (sessionOpt.isPresent()) {
                sessionTitle = sessionOpt.get().getTitle();
            }
            startTime = sessionOpt.get().getStartTime();
            endTime = sessionOpt.get().getEndTime();
        } catch (Exception e) {
        }

        return new TicketViewModel(
                ticket.getId(),
                code,
                ticket.getType(),
                ticket.getStatus(),
                ticket.getPrice(),
                sessionTitle,
                startTime,
                endTime);
    }
}