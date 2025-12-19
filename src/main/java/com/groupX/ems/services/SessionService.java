package com.groupX.ems.services;

import com.groupX.ems.models.Session;
import com.groupX.ems.repositories.PresenterSessionRepository;
import com.groupX.ems.repositories.SessionRepository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * @author 13
 */
public class SessionService {

    private final SessionRepository sessionRepository;
    private final PresenterSessionRepository presenterSessionRepository;

    public SessionService(SessionRepository sessionRepository, PresenterSessionRepository presenterSessionRepository) {
        this.sessionRepository = Objects.requireNonNull(sessionRepository);
        this.presenterSessionRepository = Objects.requireNonNull(presenterSessionRepository);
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

    // ===== Event Admin support =====
    public long countActiveSessions() {
        return sessionRepository.countActive();
    }

    public Session saveOrUpdateSession(Session session) {
        return sessionRepository.save(session);
    }

    public void deleteSessionsByIds(List<Long> ids) {
        sessionRepository.deleteByIds(ids);
    }

    public Session save(Session session) {
        return sessionRepository.save(session);
    }

    public void delete(long id) {
        sessionRepository.delete(id);
    }

    public void assignPresenterToSession(long sessionId, long presenterId) {
        presenterSessionRepository.addPresenterToSession(presenterId, sessionId);
    }

    public void removePresenterFromSession(long sessionId, long presenterId) {
        presenterSessionRepository.removePresenterFromSession(presenterId, sessionId);
    }

    public void updateSessionSchedule(long sessionId, java.time.LocalDateTime start, java.time.LocalDateTime end, String venue, int capacity) {
        sessionRepository.updateSessionSchedule(sessionId, start, end, venue, capacity);
    }
}

