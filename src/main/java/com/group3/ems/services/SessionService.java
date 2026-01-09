package com.group3.ems.services;

import com.group3.ems.models.Session;
import com.group3.ems.models.enums.EventStatus;
import com.group3.ems.models.enums.NotificationType;
import com.group3.ems.models.enums.SessionStatus;
import com.group3.ems.repositories.EventRepository;
import com.group3.ems.repositories.PresenterSessionRepository;
import com.group3.ems.repositories.SessionRepository;
import com.group3.ems.repositories.TicketRepository;
import com.group3.ems.utils.AuditActions;
import com.group3.ems.utils.AuditDetailsBuilder;
import com.group3.ems.utils.ValidationUtil;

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
public class SessionService {

    private final SessionRepository sessionRepository;
    private final PresenterSessionRepository presenterSessionRepository;
    private final EventRepository eventRepository;
    private final AuditLogService auditLogService;
    private final TicketRepository ticketRepository;
    private final NotificationService notificationService;

    public SessionService(SessionRepository sessionRepository,
                          PresenterSessionRepository presenterSessionRepository,
                          EventRepository eventRepository,
                          AuditLogService auditLogService,
                          TicketRepository ticketRepository,
                          NotificationService notificationService) {
        this.sessionRepository = Objects.requireNonNull(sessionRepository);
        this.presenterSessionRepository = Objects.requireNonNull(presenterSessionRepository);
        this.eventRepository = Objects.requireNonNull(eventRepository);
        this.auditLogService = Objects.requireNonNull(auditLogService);
        this.ticketRepository = Objects.requireNonNull(ticketRepository);
        this.notificationService = Objects.requireNonNull(notificationService);
    }

    public Optional<Session> findById(long id) {
        return sessionRepository.findById(id);
    }

    public List<Session> findAll() {
        return sessionRepository.findAll();
    }

    public List<Session> findByEventId(long eventId) {
        return sessionRepository.findByEventId(eventId);
    }

    public List<Session> findByEventIdFiltered(long eventId, String searchText, com.group3.ems.models.enums.SessionStatus status) {
        return sessionRepository.findByEventIdFiltered(eventId, searchText, status);
    }

    public Map<Long, String> findPresenterNamesBySessionIds(List<Long> sessionIds) {
        return sessionRepository.findPresenterNamesBySessionIds(sessionIds);
    }

    // ===== Event Admin support =====
    public long countActiveSessions() {
        return sessionRepository.countActive();
    }

    public Session saveOrUpdateSession(Session session) {
        validateSession(session);
        // If creating a new session (id <= 0), check if the event is CANCELLED
        if (session.getId() <= 0 && session.getEventId() > 0) {
            Optional<com.group3.ems.models.Event> event = eventRepository.findById(session.getEventId());
            if (event.isPresent() && event.get().getStatus() == EventStatus.CANCELLED) {
                throw new IllegalStateException("Cannot create session for a CANCELLED event");
            }
        }
        return sessionRepository.save(session);
    }

    public void deleteSessionsByIds(List<Long> ids) {
        sessionRepository.deleteByIds(ids);
    }

    public void cancelSessionsByEventIds(List<Long> eventIds) {
        for (Long eventId : eventIds) {
            sessionRepository.cancelSessionsByEventId(eventId);
        }
    }

    public Session save(Session session) {
        validateSession(session);
        return sessionRepository.save(session);
    }

    public void delete(long id) {
        sessionRepository.delete(id);
    }

    public void assignPresenterToSession(long sessionId, long presenterId) {
        assignPresenterToSession(sessionId, presenterId, null);
    }

    public void assignPresenterToSession(long sessionId, long presenterId, Long actorPersonId) {
        Optional<Session> session = sessionRepository.findById(sessionId);
        if (session.isEmpty()) {
            throw new IllegalArgumentException("Session not found: " + sessionId);
        }
        if (session.get().getStatus() == SessionStatus.CANCELLED) {
            throw new IllegalStateException("Cannot assign presenter to a CANCELLED session");
        }
        presenterSessionRepository.addPresenterToSession(presenterId, sessionId);

        auditLogService.logAction(
                actorPersonId,
                AuditActions.PRESENTER_ASSIGNED_TO_SESSION,
                "SESSION",
                sessionId,
                Map.of("sessionId", sessionId, "presenterId", presenterId)
        );

        // Notification: presenter assigned (non-blocking)
        try {
            Session s = session.get();
            String eventName = eventRepository.findById(s.getEventId()).map(ev -> ev.getName() != null ? ev.getName() : "").orElse("");
            notificationService.createNotification(
                    presenterId,
                    "Assigned to a session",
                    "You have been assigned to session \"" + safe(s.getTitle()) + "\""
                            + (!eventName.isBlank() ? (" in event \"" + eventName + "\".") : "."),
                    NotificationType.INFO,
                    "SESSION",
                    sessionId,
                    actorPersonId != null ? actorPersonId : presenterId
            );
        } catch (Exception ignored) {
        }
    }

    public void removePresenterFromSession(long sessionId, long presenterId) {
        removePresenterFromSession(sessionId, presenterId, null);
    }

    public void removePresenterFromSession(long sessionId, long presenterId, Long actorPersonId) {
        Optional<Session> sessionOpt = sessionRepository.findById(sessionId);
        presenterSessionRepository.removePresenterFromSession(presenterId, sessionId);
        auditLogService.logAction(
                actorPersonId,
                AuditActions.PRESENTER_REMOVED_FROM_SESSION,
                "SESSION",
                sessionId,
                Map.of("sessionId", sessionId, "presenterId", presenterId)
        );

        // Notification: presenter removed (non-blocking)
        try {
            Session s = sessionOpt.orElse(null);
            String eventName = (s != null)
                    ? eventRepository.findById(s.getEventId()).map(ev -> ev.getName() != null ? ev.getName() : "").orElse("")
                    : "";
            String msg = "You have been removed from session \""
                    + (s != null ? safe(s.getTitle()) : "")
                    + "\""
                    + (!eventName.isBlank() ? (" in event \"" + eventName + "\".") : ".");
            notificationService.createNotification(
                    presenterId,
                    "Removed from session",
                    msg,
                    NotificationType.WARNING,
                    "SESSION",
                    sessionId,
                    actorPersonId != null ? actorPersonId : 0L
            );
        } catch (Exception ignored) {
        }
    }

    public List<Long> findPresenterIdsBySessionId(long sessionId) {
        return presenterSessionRepository.findBySessionId(sessionId).stream()
                .map(com.group3.ems.models.PresenterSession::getPresenterId)
                .toList();
    }

    public void updateSessionSchedule(long sessionId, java.time.LocalDateTime start, java.time.LocalDateTime end, String venue, int capacity) {
        updateSessionSchedule(sessionId, start, end, venue, capacity, null);
    }

    public void updateSessionSchedule(long sessionId, java.time.LocalDateTime start, java.time.LocalDateTime end, String venue, int capacity, Long actorPersonId) {
        Optional<Session> session = sessionRepository.findById(sessionId);
        if (session.isEmpty()) {
            throw new IllegalArgumentException("Session not found: " + sessionId);
        }
        if (session.get().getStatus() == SessionStatus.CANCELLED) {
            throw new IllegalStateException("Cannot update schedule of a CANCELLED session");
        }
        Session before = session.get();
        sessionRepository.updateSessionSchedule(sessionId, start, end, venue, capacity);

        Optional<Session> afterOpt = sessionRepository.findById(sessionId);
        if (afterOpt.isPresent()) {
            Session after = afterOpt.get();
            auditLogService.logAction(
                    actorPersonId,
                    AuditActions.SESSION_UPDATED,
                    "SESSION",
                    sessionId,
                    AuditDetailsBuilder.forUpdate(
                            List.of("startTime", "endTime", "venue", "capacity"),
                            Map.of(
                                    "startTime", before.getStartTime(),
                                    "endTime", before.getEndTime(),
                                    "venue", before.getVenue(),
                                    "capacity", before.getCapacity()
                            ),
                            Map.of(
                                    "startTime", after.getStartTime(),
                                    "endTime", after.getEndTime(),
                                    "venue", after.getVenue(),
                                    "capacity", after.getCapacity()
                            ),
                            null
                    )
            );
        }

        // Notification: session schedule updated for attendees + presenters (non-blocking)
        try {
            Session after = sessionRepository.findById(sessionId).orElse(before);
            List<Long> attendeeIds = ticketRepository.findAttendeeIdsRegisteredForSession(sessionId);
            List<Long> presenterIds = presenterSessionRepository.findBySessionId(sessionId).stream()
                    .map(com.group3.ems.models.PresenterSession::getPresenterId)
                    .toList();

            String eventName = eventRepository.findById(after.getEventId())
                    .map(ev -> ev.getName() != null ? ev.getName() : "")
                    .orElse("");

            String when = (after.getStartTime() != null ? after.getStartTime().toString() : "?")
                    + " → "
                    + (after.getEndTime() != null ? after.getEndTime().toString() : "?");
            String msg = "Session \"" + safe(after.getTitle()) + "\" schedule updated."
                    + (!eventName.isBlank() ? (" Event: \"" + eventName + "\".") : "")
                    + " Time: " + when + "."
                    + " Venue: " + safe(after.getVenue()) + ".";

            long actor = actorPersonId != null ? actorPersonId : 0L;
            notificationService.createNotifications(attendeeIds, "Session schedule updated", msg, NotificationType.WARNING, "SESSION", sessionId, actor);
            notificationService.createNotifications(presenterIds, "Session schedule updated", msg, NotificationType.WARNING, "SESSION", sessionId, actor);
        } catch (Exception ignored) {
        }
    }

    private String safe(String v) {
        return v == null ? "" : v;
    }

    public void updateSessionDetails(long sessionId, String title, String description, com.group3.ems.models.enums.SessionStatus status) {
        updateSessionDetails(sessionId, title, description, status, null);
    }

    public void updateSessionDetails(long sessionId, String title, String description, com.group3.ems.models.enums.SessionStatus status, Long actorPersonId) {
        Optional<Session> beforeOpt = sessionRepository.findById(sessionId);
        sessionRepository.updateSessionDetails(sessionId, title, description, status);

        Optional<Session> afterOpt = sessionRepository.findById(sessionId);
        if (beforeOpt.isPresent() && afterOpt.isPresent()) {
            Session before = beforeOpt.get();
            Session after = afterOpt.get();
            boolean statusChanged = before.getStatus() != null && after.getStatus() != null && before.getStatus() != after.getStatus();
            auditLogService.logAction(
                    actorPersonId,
                    AuditActions.SESSION_UPDATED,
                    "SESSION",
                    sessionId,
                    AuditDetailsBuilder.forUpdate(
                            List.of("title", "description", "status"),
                            Map.of(
                                    "title", before.getTitle(),
                                    "description", before.getDescription(),
                                    "status", before.getStatus() != null ? before.getStatus().name() : null
                            ),
                            Map.of(
                                    "title", after.getTitle(),
                                    "description", after.getDescription(),
                                    "status", after.getStatus() != null ? after.getStatus().name() : null
                            ),
                            null
                    )
            );
            if (statusChanged) {
                auditLogService.logAction(
                        actorPersonId,
                        AuditActions.SESSION_STATUS_CHANGED,
                        "SESSION",
                        sessionId,
                        AuditDetailsBuilder.forUpdate(
                                List.of("status"),
                                Map.of("status", before.getStatus().name()),
                                Map.of("status", after.getStatus().name()),
                                null
                        )
                );
            }
        }
    }

    /**
     * Update session base price (NUMERIC(10,2) in DB). This does NOT update existing ticket prices.
     * Logs SESSION_BASE_PRICE_UPDATED when the base price actually changes.
     */
    public void updateSessionBasePrice(long sessionId, BigDecimal basePrice, long actorPersonId) {
        Optional<Session> sessionOpt = sessionRepository.findById(sessionId);
        if (sessionOpt.isEmpty()) {
            throw new IllegalArgumentException("Session not found: " + sessionId);
        }
        Session existing = sessionOpt.get();
        if (existing.getStatus() == SessionStatus.CANCELLED) {
            throw new IllegalStateException("Cannot update base price of a CANCELLED session");
        }

        BigDecimal newPrice = normalizeMoney(basePrice);
        BigDecimal oldPrice = normalizeMoney(existing.getBasePrice());

        // Persist
        sessionRepository.updateSessionBasePrice(sessionId, newPrice);

        // Audit only if changed
        if (oldPrice.compareTo(newPrice) != 0) {
            auditLogService.logAction(
                    actorPersonId,
                    AuditActions.SESSION_BASE_PRICE_UPDATED,
                    "SESSION",
                    sessionId,
                    AuditDetailsBuilder.forUpdate(
                            List.of("basePrice"),
                            Map.of("basePrice", oldPrice.toPlainString()),
                            Map.of("basePrice", newPrice.toPlainString()),
                            null
                    )
            );
        }
    }

    private BigDecimal normalizeMoney(BigDecimal v) {
        BigDecimal bd = v != null ? v : BigDecimal.ZERO;
        if (bd.compareTo(BigDecimal.ZERO) < 0) bd = BigDecimal.ZERO;
        return bd.setScale(2, RoundingMode.HALF_UP);
    }

    private void validateSession(Session s) {
        if (s == null) {
            throw validationFailed("session", "is required");
        }
        ValidationUtil.requireLengthBetween("title", s.getTitle(), 1, 200);
        if (s.getEventId() <= 0) {
            throw validationFailed("eventId", "must be > 0");
        }
        ValidationUtil.requireDateTimeRange(s.getStartTime(), s.getEndTime());
        ValidationUtil.requireLengthBetween("venue", s.getVenue(), 1, 200);
        // IMPORTANT: must match DB CHECK constraint (Phase 1) => capacity > 0
        ValidationUtil.requireMin("capacity", s.getCapacity(), 1);
        BigDecimal bp = s.getBasePrice() != null ? s.getBasePrice() : BigDecimal.ZERO;
        ValidationUtil.requireMin("basePrice", bp, BigDecimal.ZERO);

        // Optional safety: discourage sessions scheduled outside reasonable event date boundaries (light check)
        Optional<com.group3.ems.models.Event> eventOpt = eventRepository.findById(s.getEventId());
        if (eventOpt.isPresent()) {
            com.group3.ems.models.Event ev = eventOpt.get();
            if (ev.getStartDate() != null && s.getStartTime() != null) {
                LocalDate sd = s.getStartTime().toLocalDate();
                if (sd.isBefore(ev.getStartDate())) {
                    throw validationFailed("startDateTime", "must not be before event startDate");
                }
            }
            if (ev.getEndDate() != null && s.getEndTime() != null) {
                LocalDate ed = s.getEndTime().toLocalDate();
                if (ed.isAfter(ev.getEndDate())) {
                    throw validationFailed("endDateTime", "must not be after event endDate");
                }
            }
        }
    }

    private IllegalArgumentException validationFailed(String field, String message) {
        return new IllegalArgumentException("Validation failed: " + field + " - " + message);
    }
}

