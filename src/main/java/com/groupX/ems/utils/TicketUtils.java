
package com.groupX.ems.utils;

import com.groupX.ems.models.Ticket;
import com.groupX.ems.models.enums.TicketStatus;
import com.groupX.ems.models.enums.TicketType;
import com.groupX.ems.repositories.TicketRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;

public class TicketUtils {

    private static final Logger LOGGER = LoggerFactory.getLogger(TicketUtils.class);

    public static Ticket generateAutoTicket(TicketRepository ticketRepository, long attendeeId, long sessionId) {
        Ticket ticket = new Ticket();
        ticket.setAttendeeId(attendeeId);
        ticket.setSessionId(sessionId);
        ticket.setType(TicketType.STANDARD);
        ticket.setPrice(BigDecimal.ZERO);
        ticket.setStatus(TicketStatus.ACTIVE);
        try {
            Ticket createdTicket = ticketRepository.createTicket(ticket);
            LOGGER.info("Auto-generated ticket ID {} for Attendee {} Session {}", createdTicket.getId(), attendeeId,
                    sessionId);
            return createdTicket;
        } catch (Exception e) {
            LOGGER.error("Failed to auto-generate ticket", e);
            throw new RuntimeException("Error generating ticket: " + e.getMessage());
        }
    }
}