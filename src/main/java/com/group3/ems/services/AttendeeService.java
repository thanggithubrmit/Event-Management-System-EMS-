package com.group3.ems.services;

/**
 * @author group3
 */

import com.group3.ems.models.Event;
import com.group3.ems.models.Session;
import com.group3.ems.models.Ticket;
import com.group3.ems.models.enums.EventStatus;
import com.group3.ems.models.enums.NotificationType;
import com.group3.ems.models.enums.SessionStatus;
import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.models.enums.TicketType;
import com.group3.ems.models.enums.Role;
import com.group3.ems.models.filters.TicketFilter;
import com.group3.ems.repositories.AttendeeRepository;
import com.group3.ems.repositories.EventRepository;
import com.group3.ems.repositories.PersonRepository;
import com.group3.ems.repositories.SessionRepository;
import com.group3.ems.repositories.TicketRepository;
import com.group3.ems.utils.CsvExportUtil;
import com.group3.ems.utils.AuditActions;
import com.group3.ems.utils.AuditDetailsBuilder;
import com.group3.ems.utils.TicketUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class AttendeeService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AttendeeService.class);

    private final AttendeeRepository attendeeRepository;
    private final SessionRepository sessionRepository;
    private final TicketRepository ticketRepository;
    private final PersonRepository personRepository;
    private final EventRepository eventRepository;
    private final TicketService ticketService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public AttendeeService(AttendeeRepository attendeeRepository,
            SessionRepository sessionRepository,
            TicketRepository ticketRepository,
            EventRepository eventRepository,
            PersonRepository personRepository,
            TicketService ticketService,
            AuditLogService auditLogService,
            NotificationService notificationService) {
        this.attendeeRepository = Objects.requireNonNull(attendeeRepository);
        this.sessionRepository = Objects.requireNonNull(sessionRepository);
        this.ticketRepository = Objects.requireNonNull(ticketRepository);
        this.eventRepository = Objects.requireNonNull(eventRepository);
        this.personRepository = Objects.requireNonNull(personRepository);
        this.ticketService = Objects.requireNonNull(ticketService);
        this.auditLogService = Objects.requireNonNull(auditLogService);
        this.notificationService = Objects.requireNonNull(notificationService);
    }

    public void registerForSession(long attendeeId, long sessionId, TicketType ticketType) {
        // 1. Validate Session exists
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found."));

        // 2. Validate Session Status - Cannot register for CANCELLED sessions
        if (session.getStatus() == SessionStatus.CANCELLED) {
            throw new IllegalStateException("Cannot register for a cancelled session.");
        }

        // 3. Validate Parent Event Status - Cannot register if event is CANCELLED
        Optional<Event> eventOpt = eventRepository.findById(session.getEventId());
        if (eventOpt.isPresent() && eventOpt.get().getStatus() == EventStatus.CANCELLED) {
            throw new IllegalStateException("Cannot register for a session in a cancelled event.");
        }

        // 4. Validate Time - Cannot register after session has started
        if (session.getStartTime() != null && session.getStartTime().isBefore(LocalDateTime.now())) {
            throw new IllegalStateException("Cannot register for a session that has already started.");
        }

        // 5. Validate Capacity - Check if session is full
        if (session.getCapacity() > 0) {
            Map<Long, Integer> registeredCountMap = ticketRepository.countRegisteredBySessionIds(List.of(sessionId));
            int registeredCount = registeredCountMap.getOrDefault(sessionId, 0);
            if (registeredCount >= session.getCapacity()) {
                throw new IllegalStateException(
                        "Session is full. Capacity: " + session.getCapacity() + ", Registered: " + registeredCount);
            }
        }

        // 6. Check if already has an ACTIVE ticket
        List<Ticket> existingTickets = ticketRepository.findTicketsByAttendee(attendeeId, null);
        boolean alreadyHasTicket = existingTickets.stream()
                .anyMatch(t -> t.getSessionId() == sessionId && t.getStatus() == TicketStatus.ACTIVE);

        if (alreadyHasTicket) {
            throw new IllegalStateException("You are already registered for this session.");
        }

        // 7. Manage Schedule Entry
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

        // 8. Generate Ticket with automatic price calculation (pricing logic is centralized in TicketService)
        Ticket ticket = new Ticket();
        ticket.setAttendeeId(attendeeId);
        ticket.setSessionId(sessionId);
        TicketType type = ticketType != null ? ticketType : TicketType.STANDARD;
        ticket.setType(type);
        ticket.setStatus(TicketStatus.ACTIVE);
        // If price is not explicitly provided, we calculate it from session.basePrice + ticket type.
        BigDecimal calculatedPrice = ticketService.calculateTicketPrice(session, type);
        ticket.setPrice(calculatedPrice);

        Ticket createdTicket = ticketRepository.createTicket(ticket);

        // Audit: ticket created (include calculated price)
        auditLogService.logAction(
                attendeeId,
                AuditActions.TICKET_CREATED,
                "TICKET",
                createdTicket.getId(),
                Map.of(
                        "attendeeId", attendeeId,
                        "sessionId", sessionId,
                        "ticketType", type.name(),
                        "price", safeMoney(createdTicket.getPrice())
                )
        );

        // Audit: attendee registered session (include price)
        auditLogService.logAction(
                attendeeId,
                AuditActions.ATTENDEE_REGISTER_SESSION,
                "SESSION",
                sessionId,
                AuditDetailsBuilder.forRegistration(
                        attendeeId,
                        sessionId,
                        createdTicket.getId(),
                        type.name(),
                        createdTicket.getPrice()
                )
        );

        // Notification: registration confirmed (non-blocking)
        try {
            String eventName = eventOpt.isPresent() ? safe(eventOpt.get().getName()) : "";
            notificationService.createNotification(
                    attendeeId,
                    "Registration confirmed",
                    "You are registered for session \"" + safe(session.getTitle()) + "\""
                            + (!eventName.isBlank() ? (" in event \"" + eventName + "\".") : "."),
                    NotificationType.INFO,
                    "TICKET",
                    createdTicket.getId(),
                    attendeeId
            );
        } catch (Exception ignored) {
            // must not block
        }

        // Notification: event admin alert when session just reached full capacity (non-blocking)
        try {
            if (session.getCapacity() > 0) {
                int regNow = ticketRepository.countRegisteredBySessionIds(List.of(sessionId)).getOrDefault(sessionId, 0);
                if (regNow == session.getCapacity()) {
                    List<Long> adminIds = personRepository.findAllByRole(Role.EVENT_ADMIN).stream().map(com.group3.ems.models.Person::getId).toList();
                    String eventName = eventOpt.isPresent() ? safe(eventOpt.get().getName()) : "";
                    notificationService.createNotifications(
                            adminIds,
                            "Session reached full capacity",
                            "Session \"" + safe(session.getTitle()) + "\""
                                    + (!eventName.isBlank() ? (" in event \"" + eventName + "\"") : "")
                                    + " is now FULL (" + regNow + "/" + session.getCapacity() + ").",
                            NotificationType.INFO,
                            "SESSION",
                            sessionId,
                            attendeeId
                    );
                }
            }
        } catch (Exception ignored) {
            // must not block
        }

        // 9. Generate Visual Ticket Image + PDF (no payment processing)
        try {
            Optional<com.group3.ems.models.Person> attendeeOpt = personRepository.findById(attendeeId);
            eventOpt = eventRepository.findById(session.getEventId());

            if (attendeeOpt.isPresent() && eventOpt.isPresent()) {
                // Generate PNG Image
                TicketUtils.generateTicketImage(createdTicket, eventOpt.get(), session, attendeeOpt.get());
                // Generate PDF
                TicketUtils.generateTicketPDF(createdTicket, eventOpt.get(), session, attendeeOpt.get());
            } else {
                LOGGER.warn("Could not generate visual/PDF ticket: Missing person or event data.");
            }
        } catch (Exception e) {
            LOGGER.error("Failed to generate ticket files", e);
        }
    }

    private String safeMoney(BigDecimal v) {
        if (v == null) return "0.00";
        try {
            return v.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
        } catch (Exception e) {
            return "0.00";
        }
    }

    private String safe(String v) {
        return v == null ? "" : v;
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
            auditLogService.logAction(
                    ticket.getAttendeeId(),
                    AuditActions.TICKET_STATUS_CHANGED,
                    "TICKET",
                    ticketId,
                    AuditDetailsBuilder.forUpdate(
                            List.of("status"),
                            Map.of("status", TicketStatus.ACTIVE.name()),
                            Map.of("status", TicketStatus.CANCELLED.name()),
                            "Attendee cancel"
                    )
            );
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

        // Notification: registration cancelled (non-blocking)
        try {
            Session session = sessionRepository.findById(ticket.getSessionId()).orElse(null);
            String sessionTitle = session != null ? safe(session.getTitle()) : "";
            notificationService.createNotification(
                    ticket.getAttendeeId(),
                    "Registration cancelled",
                    "Your registration"
                            + (!sessionTitle.isBlank() ? (" for session \"" + sessionTitle + "\"") : "")
                            + " has been cancelled.",
                    NotificationType.ALERT,
                    "TICKET",
                    ticketId,
                    ticket.getAttendeeId()
            );
        } catch (Exception ignored) {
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
                auditLogService.logAction(
                        attendeeId,
                        AuditActions.ATTENDEE_CANCEL_REGISTRATION,
                        "SESSION",
                        sessionId,
                        Map.of(
                                "attendeeId", attendeeId,
                                "sessionId", sessionId,
                                "ticketId", ticketToCancel.get().getId()
                        )
                );

                // Notification: registration cancelled (non-blocking)
                try {
                    Session session = sessionRepository.findById(sessionId).orElse(null);
                    String sessionTitle = session != null ? safe(session.getTitle()) : "";
                    notificationService.createNotification(
                            attendeeId,
                            "Registration cancelled",
                            "Your registration"
                                    + (!sessionTitle.isBlank() ? (" for session \"" + sessionTitle + "\"") : "")
                                    + " has been cancelled.",
                            NotificationType.ALERT,
                            "SESSION",
                            sessionId,
                            attendeeId
                    );
                } catch (Exception ignored) {
                }
            } else {
                LOGGER.warn("Schedule removed but no active ticket found for attendee {} session {}", attendeeId,
                        sessionId);
            }

        } catch (Exception e) {
            LOGGER.error("Cancellation failed for attendee {} session {}", attendeeId, sessionId, e);
            throw new RuntimeException("Cancellation failed: " + e.getMessage(), e);
        }
    }

    public Path exportTicketsToCsv(Path outputFile, List<String[]> rows, long attendeeId) {
        try {
            CsvExportUtil.writeCsv(outputFile, rows);
            int rowCount = Math.max(0, (rows != null ? rows.size() : 0) - 1);
            auditLogService.logAction(
                    attendeeId,
                    AuditActions.EXPORT_TICKETS,
                    "TICKET",
                    null,
                    AuditDetailsBuilder.forExport("TICKETS", Map.of(), rowCount)
            );
            return outputFile;
        } catch (Exception e) {
            throw new RuntimeException("Export tickets failed", e);
        }
    }

    public Path exportScheduleToCsv(Path outputFile, List<String[]> rows, long attendeeId) {
        try {
            CsvExportUtil.writeCsv(outputFile, rows);
            int rowCount = Math.max(0, (rows != null ? rows.size() : 0) - 1);
            auditLogService.logAction(
                    attendeeId,
                    AuditActions.EXPORT_SCHEDULE,
                    "SCHEDULE",
                    null,
                    AuditDetailsBuilder.forExport("SCHEDULE", Map.of(), rowCount)
            );
            return outputFile;
        } catch (Exception e) {
            throw new RuntimeException("Export schedule failed", e);
        }
    }
}