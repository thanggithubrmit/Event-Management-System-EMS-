package com.groupX.ems.services;

import com.groupX.ems.models.Ticket;
import com.groupX.ems.models.enums.TicketStatus;
import com.groupX.ems.models.filters.TicketFilter;
import com.groupX.ems.repositories.TicketRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * @author 13
 */
public class TicketService {

    private final TicketRepository ticketRepository;

    public TicketService(TicketRepository ticketRepository) {
        this.ticketRepository = Objects.requireNonNull(ticketRepository);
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

    public Map<Long, Integer> countRegisteredBySessionIds(List<Long> sessionIds) {
        return ticketRepository.countRegisteredBySessionIds(sessionIds);
    }
}

