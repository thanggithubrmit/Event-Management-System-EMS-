package com.group3.ems.services;

import com.group3.ems.models.Ticket;
import com.group3.ems.models.enums.EventStatus;
import com.group3.ems.models.enums.SessionStatus;
import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.models.enums.TicketType;
import com.group3.ems.models.filters.TicketFilter;
import com.group3.ems.repositories.EventRepository;
import com.group3.ems.repositories.SessionRepository;
import com.group3.ems.repositories.TicketRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * @author group3
 */
public class TicketService {

    private final TicketRepository ticketRepository;
    private final EventRepository eventRepository;
    private final SessionRepository sessionRepository;

    public TicketService(TicketRepository ticketRepository, EventRepository eventRepository, SessionRepository sessionRepository) {
        this.ticketRepository = Objects.requireNonNull(ticketRepository);
        this.eventRepository = Objects.requireNonNull(eventRepository);
        this.sessionRepository = Objects.requireNonNull(sessionRepository);
    }

    public Optional<Ticket> findById(long id) {
        return ticketRepository.findById(id);
    }

    public List<Ticket> findAll() {
        return ticketRepository.findAll();
    }

    public Ticket save(Ticket ticket) {
        return ticketRepository.save(ticket);
    }

    public void delete(long id) {
        ticketRepository.delete(id);
    }

    public void updateTicketStatus(long ticketId, TicketStatus status) {
        // Prevent changing CANCELLED tickets back to ACTIVE
        Optional<Ticket> ticket = ticketRepository.findById(ticketId);
        if (ticket.isPresent() && ticket.get().getStatus() == TicketStatus.CANCELLED && status == TicketStatus.ACTIVE) {
            throw new IllegalStateException("Cannot change a CANCELLED ticket back to ACTIVE");
        }
        ticketRepository.updateTicketStatus(ticketId, status);
    }

    public List<Ticket> findTicketsByAttendee(long attendeeId, TicketFilter filter) {
        return ticketRepository.findTicketsByAttendee(attendeeId, filter);
    }

    public List<Ticket> findTicketsByEvent(long eventId) {
        return ticketRepository.findTicketsByEvent(eventId);
    }

    public List<Ticket> findTicketsBySession(long sessionId) {
        return ticketRepository.findTicketsBySession(sessionId);
    }

    // ===== Event Admin support =====
    public long countActiveRegistrations() {
        return ticketRepository.countByStatuses(List.of(TicketStatus.ACTIVE, TicketStatus.USED));
    }

    public List<Ticket> findTicketsForAdmin(Long eventId, TicketStatus status, LocalDate from, LocalDate to) {
        return ticketRepository.findForAdmin(eventId, status, from, to);
    }

    public List<Ticket> findTicketsForAdmin(Long eventId,
                                            Long sessionId,
                                            TicketStatus status,
                                            LocalDate from,
                                            LocalDate to,
                                            String searchText) {
        return ticketRepository.findForAdmin(eventId, sessionId, status, from, to, searchText);
    }

    public int bulkGenerateTicketsForEvent(long eventId, TicketType type, BigDecimal price) {
        Optional<com.group3.ems.models.Event> event = eventRepository.findById(eventId);
        if (event.isEmpty()) {
            throw new IllegalArgumentException("Event not found: " + eventId);
        }
        if (event.get().getStatus() == EventStatus.CANCELLED) {
            throw new IllegalStateException("Cannot generate tickets for a CANCELLED event");
        }
        return ticketRepository.bulkGenerateTicketsForEvent(eventId, type, price);
    }

    public int bulkGenerateTicketsForSession(long sessionId, TicketType type, BigDecimal price) {
        Optional<com.group3.ems.models.Session> session = sessionRepository.findById(sessionId);
        if (session.isEmpty()) {
            throw new IllegalArgumentException("Session not found: " + sessionId);
        }
        if (session.get().getStatus() == SessionStatus.CANCELLED) {
            throw new IllegalStateException("Cannot generate tickets for a CANCELLED session");
        }
        // Also check if the event is CANCELLED
        Optional<com.group3.ems.models.Event> event = eventRepository.findById(session.get().getEventId());
        if (event.isPresent() && event.get().getStatus() == EventStatus.CANCELLED) {
            throw new IllegalStateException("Cannot generate tickets for a session in a CANCELLED event");
        }
        return ticketRepository.bulkGenerateTicketsForSession(sessionId, type, price);
    }

    public Map<Long, Integer> countRegisteredBySessionIds(List<Long> sessionIds) {
        return ticketRepository.countRegisteredBySessionIds(sessionIds);
    }
}

