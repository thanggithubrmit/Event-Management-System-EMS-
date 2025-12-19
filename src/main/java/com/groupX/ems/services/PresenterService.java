package com.groupX.ems.services;

/**
 * @author 13
 */

import com.groupX.ems.models.Presenter;
import com.groupX.ems.repositories.PresenterRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class PresenterService {

    private static final Logger LOGGER = LoggerFactory.getLogger(PresenterService.class);
    private final PresenterRepository presenterRepository;

    public PresenterService(PresenterRepository presenterRepository) {
        this.presenterRepository = Objects.requireNonNull(presenterRepository);
    }

    public List<Presenter> findPublicPresentersByEventId(long eventId) {
        try {
            return presenterRepository.findByEventId(eventId);
        } catch (Exception e) {
            LOGGER.error("Failed to load presenters for event {}", eventId, e);
            return List.of();
        }
    }

    public List<Presenter> findFeaturedPresenters(int limit) {
        try {
            return presenterRepository.findFeaturedPresenters(limit);
        } catch (Exception e) {
            LOGGER.error("Failed to load featured presenters", e);
            return List.of();
        }
    }

    public Optional<Presenter> findById(long presenterId) {
        try {
            return presenterRepository.findById(presenterId);
        } catch (Exception e) {
            LOGGER.error("Failed to find presenter {}", presenterId, e);
            return Optional.empty();
        }
    }

    public List<com.groupX.ems.models.Session> findUpcomingSessions(long presenterId, java.time.LocalDateTime from) {
        try {
            List<com.groupX.ems.models.Session> sessions = presenterRepository.findSessionsByPresenter(presenterId);
            if (from == null) {
                return sessions;
            }
            return sessions.stream()
                    .filter(s -> s.getStartTime() != null && !s.getStartTime().isBefore(from))
                    .toList();
        } catch (Exception e) {
            LOGGER.error("Failed to load upcoming sessions for presenter {}", presenterId, e);
            return List.of();
        }
    }

    public void updatePresenterProfile(long presenterId, String bio, com.groupX.ems.models.enums.PresenterRole presenterRole) {
        presenterRepository.updatePresenterProfile(presenterId, bio, presenterRole);
    }
}

