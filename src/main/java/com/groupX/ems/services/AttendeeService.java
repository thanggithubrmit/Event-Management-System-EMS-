package com.groupX.ems.services;

import com.groupX.ems.models.Event;
import com.groupX.ems.models.Person;

/**
 * @author 13
 */

import com.groupX.ems.models.Session;
import com.groupX.ems.models.Ticket;
import com.groupX.ems.models.enums.TicketStatus;
import com.groupX.ems.models.enums.TicketType;
import com.groupX.ems.models.filters.TicketFilter;
import com.groupX.ems.repositories.AttendeeRepository;
import com.groupX.ems.repositories.EventRepository;
import com.groupX.ems.repositories.PersonRepository;
import com.groupX.ems.repositories.SessionRepository;
import com.groupX.ems.repositories.TicketRepository;
import com.groupX.ems.utils.TicketUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class AttendeeService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AttendeeService.class);

    private final AttendeeRepository attendeeRepository;
    private final SessionRepository sessionRepository;
    private final TicketRepository ticketRepository;
    private final PersonRepository personRepository;
    private final EventRepository eventRepository;

    public AttendeeService(AttendeeRepository attendeeRepository,
            SessionRepository sessionRepository,
            TicketRepository ticketRepository,
            EventRepository eventRepository,
            PersonRepository personRepository) {
        this.attendeeRepository = Objects.requireNonNull(attendeeRepository);
        this.sessionRepository = Objects.requireNonNull(sessionRepository);
        this.ticketRepository = Objects.requireNonNull(ticketRepository);
        this.eventRepository = Objects.requireNonNull(eventRepository);
        this.personRepository = Objects.requireNonNull(personRepository);
    }

    public void registerForSession(long attendeeId, long sessionId) {
        // 1. Validate Session
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found."));

        // 2. Check if already has an ACTIVE ticket
        List<Ticket> existingTickets = ticketRepository.findTicketsByAttendee(attendeeId, null);
        boolean alreadyHasTicket = existingTickets.stream()
                .anyMatch(t -> t.getSessionId() == sessionId && t.getStatus() == TicketStatus.ACTIVE);

        if (alreadyHasTicket) {
            throw new IllegalStateException("You are already registered for this session.");
        }

        // 3. Manage Schedule Entry
        boolean alreadyScheduled = attendeeRepository.findRegisteredSessions(attendeeId)
                .stream()
                .anyMatch(s -> s.getId() == sessionId);

        if (!alreadyScheduled) {
            try {
                attendeeRepository.registerForSession(attendeeId, sessionId);
            } catch (Exception e) {
                LOGGER.warn("Concurrent schedule insert detected: {}", e.getMessage());
            }
        } else {
            LOGGER.info("Attendee {} already has session {} in schedule. Proceeding to ticket generation.", attendeeId,
                    sessionId);
        }

        // 4. Generate Ticket
        Ticket ticket = TicketUtils.generateAutoTicket(ticketRepository, attendeeId, sessionId);

        // 5. Generate Visual Ticket Image
        try {
            Optional<Person> attendeeOpt = personRepository.findById(attendeeId);
            Optional<Event> eventOpt = eventRepository.findById(session.getEventId());

            if (attendeeOpt.isPresent() && eventOpt.isPresent()) {
                // Generate PNG Image
                TicketUtils.generateTicketImage(ticket, eventOpt.get(), session, attendeeOpt.get());
                // Generate PDF
                TicketUtils.generateTicketPDF(ticket, eventOpt.get(), session, attendeeOpt.get());
            } else {
                LOGGER.warn("Could not generate visual/PDF ticket: Missing person or event data.");
            }
        } catch (Exception e) {
            LOGGER.error("Failed to generate ticket files", e);
        }
    }

    public void cancelRegistration(long ticketId) {
        Optional<Ticket> ticketOpt = ticketRepository.findById(ticketId);
        if (ticketOpt.isEmpty()) {
            throw new IllegalArgumentException("Ticket not found.");
        }

        Ticket ticket = ticketOpt.get();

        // 1. Cancel the Ticket (This invalidates the Ticket and its QR code)
        if (ticket.getStatus() != TicketStatus.CANCELLED) {
            ticketRepository.updateTicketStatus(ticketId, TicketStatus.CANCELLED);
            LOGGER.info("Ticket {} set to CANCELLED.", ticketId);
            TicketUtils.invalidateQr(ticketId);
        } else {
            LOGGER.warn("Ticket {} was already cancelled.", ticketId);
        }

        // 2. Remove from Schedule (This frees up the user's time slot)
        try {
            attendeeRepository.cancelRegistration(ticket.getAttendeeId(), ticket.getSessionId());
            LOGGER.info("Removed schedule entry for Attendee {} Session {}", ticket.getAttendeeId(),
                    ticket.getSessionId());
        } catch (Exception e) {
            LOGGER.error("Failed to remove schedule entry", e);
            // Non-blocking: Ticket is already cancelled, so the main goal is achieved.
        }
    }

    public void cancelRegistration(long attendeeId, long sessionId) {
        try {
            // 1. Remove Schedule
            attendeeRepository.cancelRegistration(attendeeId, sessionId);

            // 2. Find and Cancel Ticket
            TicketFilter filter = new TicketFilter(null, TicketStatus.ACTIVE, null, null);
            List<Ticket> userTickets = ticketRepository.findTicketsByAttendee(attendeeId, filter);

            Optional<Ticket> ticketToCancel = userTickets.stream()
                    .filter(t -> t.getSessionId() == sessionId)
                    .findFirst();

            if (ticketToCancel.isPresent()) {
                ticketRepository.updateTicketStatus(ticketToCancel.get().getId(), TicketStatus.CANCELLED);
                LOGGER.info("Cancelled registration and ticket for attendee {} session {}", attendeeId, sessionId);
            } else {
                LOGGER.warn("Schedule removed but no active ticket found for attendee {} session {}", attendeeId,
                        sessionId);
            }

        } catch (Exception e) {
            LOGGER.error("Cancellation failed for attendee {} session {}", attendeeId, sessionId, e);
            throw new RuntimeException("Cancellation failed: " + e.getMessage(), e);
        }
    }
}