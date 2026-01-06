package com.group3.ems.services;

import com.group3.ems.models.Ticket;
import com.group3.ems.models.Session;
import com.group3.ems.models.enums.EventStatus;
import com.group3.ems.models.enums.SessionStatus;
import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.models.enums.TicketType;
import com.group3.ems.models.filters.TicketFilter;
import com.group3.ems.repositories.EventRepository;
import com.group3.ems.repositories.SessionRepository;
import com.group3.ems.repositories.TicketRepository;
import com.group3.ems.utils.AuditActions;

import java.math.BigDecimal;
import java.math.RoundingMode;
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
    private final AuditLogService auditLogService;

    private static final BigDecimal ONE = new BigDecimal("1.0");
    private static final BigDecimal VIP_MULTIPLIER = new BigDecimal("1.5");
    private static final BigDecimal STUDENT_MULTIPLIER = new BigDecimal("0.7");

    public TicketService(TicketRepository ticketRepository,
                         EventRepository eventRepository,
                         SessionRepository sessionRepository,
                         AuditLogService auditLogService) {
        this.ticketRepository = Objects.requireNonNull(ticketRepository);
        this.eventRepository = Objects.requireNonNull(eventRepository);
        this.sessionRepository = Objects.requireNonNull(sessionRepository);
        this.auditLogService = Objects.requireNonNull(auditLogService);
    }

    /**
     * Calculate the final ticket price based on session base price and ticket type.
     *
     * Mandatory business rules:
     * - FREE -> 0
     * - STANDARD -> basePrice
     * - VIP -> basePrice * 1.5
     * - STUDENT -> basePrice * 0.7
     * - OTHER -> basePrice
     *
     * Additional constraints:
     * - basePrice is never negative (treat negative as 0 defensively)
     * - if basePrice == 0 -> always 0
     * - BigDecimal only; round to 2dp HALF_UP
     * - never returns null
     */
    public BigDecimal calculateTicketPrice(Session session, TicketType type) {
        BigDecimal base = BigDecimal.ZERO;
        if (session != null && session.getBasePrice() != null) {
            base = session.getBasePrice();
        }
        if (base.compareTo(BigDecimal.ZERO) < 0) {
            base = BigDecimal.ZERO;
        }

        // If base price is 0, all ticket prices are 0 by rule.
        if (base.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        TicketType tt = type != null ? type : TicketType.STANDARD;
        if (tt == TicketType.FREE) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal multiplier = switch (tt) {
            case VIP -> VIP_MULTIPLIER;
            case STUDENT -> STUDENT_MULTIPLIER;
            case STANDARD, OTHER -> ONE;
            case FREE -> BigDecimal.ZERO; // already handled
        };

        BigDecimal result = base.multiply(multiplier);
        if (result.compareTo(BigDecimal.ZERO) < 0) {
            result = BigDecimal.ZERO;
        }
        return result.setScale(2, RoundingMode.HALF_UP);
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
        int created = ticketRepository.bulkGenerateTicketsForEvent(eventId, type, price);
        auditLogService.logAction(
                null,
                AuditActions.TICKET_CREATED,
                "EVENT",
                eventId,
                java.util.Map.of(
                        "eventId", eventId,
                        "createdCount", created,
                        "ticketType", type != null ? type.name() : "STANDARD",
                        "price", price != null ? price.setScale(2, RoundingMode.HALF_UP).toPlainString() : "0.00"
                )
        );
        return created;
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
        int created = ticketRepository.bulkGenerateTicketsForSession(sessionId, type, price);
        auditLogService.logAction(
                null,
                AuditActions.TICKET_CREATED,
                "SESSION",
                sessionId,
                java.util.Map.of(
                        "sessionId", sessionId,
                        "createdCount", created,
                        "ticketType", type != null ? type.name() : "STANDARD",
                        "price", price != null ? price.setScale(2, RoundingMode.HALF_UP).toPlainString() : "0.00"
                )
        );
        return created;
    }

    public Map<Long, Integer> countRegisteredBySessionIds(List<Long> sessionIds) {
        return ticketRepository.countRegisteredBySessionIds(sessionIds);
    }
}

