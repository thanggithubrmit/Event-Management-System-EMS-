package com.group3.ems.services;

import com.group3.ems.models.Session;
import com.group3.ems.models.enums.EventStatus;
import com.group3.ems.models.enums.SessionStatus;
import com.group3.ems.repositories.EventRepository;
import com.group3.ems.repositories.PresenterSessionRepository;
import com.group3.ems.repositories.SessionRepository;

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

    public SessionService(SessionRepository sessionRepository, PresenterSessionRepository presenterSessionRepository, EventRepository eventRepository) {
        this.sessionRepository = Objects.requireNonNull(sessionRepository);
        this.presenterSessionRepository = Objects.requireNonNull(presenterSessionRepository);
        this.eventRepository = Objects.requireNonNull(eventRepository);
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
        return sessionRepository.save(session);
    }

    public void delete(long id) {
        sessionRepository.delete(id);
    }

    public void assignPresenterToSession(long sessionId, long presenterId) {
        Optional<Session> session = sessionRepository.findById(sessionId);
        if (session.isEmpty()) {
            throw new IllegalArgumentException("Session not found: " + sessionId);
        }
        if (session.get().getStatus() == SessionStatus.CANCELLED) {
            throw new IllegalStateException("Cannot assign presenter to a CANCELLED session");
        }
        presenterSessionRepository.addPresenterToSession(presenterId, sessionId);
    }

    public void removePresenterFromSession(long sessionId, long presenterId) {
        presenterSessionRepository.removePresenterFromSession(presenterId, sessionId);
    }

    public List<Long> findPresenterIdsBySessionId(long sessionId) {
        return presenterSessionRepository.findBySessionId(sessionId).stream()
                .map(com.group3.ems.models.PresenterSession::getPresenterId)
                .toList();
    }

    public void updateSessionSchedule(long sessionId, java.time.LocalDateTime start, java.time.LocalDateTime end, String venue, int capacity) {
        Optional<Session> session = sessionRepository.findById(sessionId);
        if (session.isEmpty()) {
            throw new IllegalArgumentException("Session not found: " + sessionId);
        }
        if (session.get().getStatus() == SessionStatus.CANCELLED) {
            throw new IllegalStateException("Cannot update schedule of a CANCELLED session");
        }
        sessionRepository.updateSessionSchedule(sessionId, start, end, venue, capacity);
    }

    public void updateSessionDetails(long sessionId, String title, String description, com.group3.ems.models.enums.SessionStatus status) {
        sessionRepository.updateSessionDetails(sessionId, title, description, status);
    }
}

