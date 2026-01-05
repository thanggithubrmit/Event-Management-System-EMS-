package com.group3.ems.services;

/**
 * @author group3
 */

import com.group3.ems.models.Presenter;
import com.group3.ems.models.Session;
import com.group3.ems.models.SessionMaterial;
import com.group3.ems.models.enums.EventType;
import com.group3.ems.repositories.PresenterRepository;
import com.group3.ems.repositories.PresenterSessionRepository;
import com.group3.ems.repositories.SessionMaterialRepository;
import com.group3.ems.repositories.SessionRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

public class PresenterService {

    private static final Logger LOGGER = LoggerFactory.getLogger(PresenterService.class);
    private final PresenterRepository presenterRepository;
    private final SessionRepository sessionRepository;
    private final PresenterSessionRepository presenterSessionRepository;
    private final SessionMaterialRepository sessionMaterialRepository;

    public PresenterService(PresenterRepository presenterRepository,
            SessionRepository sessionRepository,
            PresenterSessionRepository presenterSessionRepository,
            SessionMaterialRepository sessionMaterialRepository) {
        this.presenterRepository = Objects.requireNonNull(presenterRepository);
        this.sessionRepository = Objects.requireNonNull(sessionRepository);
        this.presenterSessionRepository = Objects.requireNonNull(presenterSessionRepository);
        this.sessionMaterialRepository = Objects.requireNonNull(sessionMaterialRepository);
    }

    public List<Session> getAssignedSessions(long presenterId) {
        return sessionRepository.findByPresenter(presenterId);
    }

    public void uploadMaterial(long sessionId, long presenterId, File file) {
        if (file == null || !file.exists()) {
            throw new IllegalArgumentException("Invalid file.");
        }

        try {
            byte[] fileData = Files.readAllBytes(file.toPath());
            String mimeType = Files.probeContentType(file.toPath());
            if (mimeType == null)
                mimeType = "application/octet-stream";

            SessionMaterial material = new SessionMaterial();
            material.setSessionId(sessionId);
            material.setUploadedBy(presenterId);
            material.setFileName(file.getName());
            material.setMimeType(mimeType);
            material.setFileData(fileData);

            sessionMaterialRepository.save(material);
        } catch (IOException e) {
            throw new RuntimeException("Error reading file: " + e.getMessage(), e);
        }
    }

    public Map<String, Integer> getAudienceStats(long presenterId) {
        // Repository already returns Map<String, Integer> here
        return presenterRepository.getSessionAudienceStats(presenterId);
    }

    public Map<String, Integer> getEventTypeStats(long presenterId) {
        // 1. Get raw stats from Repo (Map<EventType, Long>)
        Map<EventType, Long> repoStats = presenterRepository.getEventTypeDistribution(presenterId);

        // 2. Convert to Map<String, Integer> for Controller/View
        return repoStats.entrySet().stream()
                .collect(Collectors.toMap(
                        e -> e.getKey().name(), // Convert Enum to String
                        e -> e.getValue().intValue() // Convert Long to Integer
                ));
    }

    public Map<String, Integer> getEngagementTrends(long presenterId) {
        // 1. Get raw stats from Repo (Map<LocalDate, Integer>)
        Map<LocalDate, Integer> repoStats = presenterRepository.getEngagementTrends(presenterId);

        // 2. Convert to Map<String, Integer> using LinkedHashMap to keep date order
        Map<String, Integer> result = new LinkedHashMap<>();
        repoStats.forEach((date, count) -> result.put(date.toString(), count));
        return result;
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

    public List<com.group3.ems.models.Session> findUpcomingSessions(long presenterId, java.time.LocalDateTime from) {
        try {
            List<com.group3.ems.models.Session> sessions = presenterRepository.findSessionsByPresenter(presenterId);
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

    public void updatePresenterProfile(long presenterId, String bio,
            com.group3.ems.models.enums.PresenterRole presenterRole) {
        presenterRepository.updatePresenterProfile(presenterId, bio, presenterRole);
    }
}
