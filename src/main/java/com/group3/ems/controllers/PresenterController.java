package com.group3.ems.controllers;

/**
 * @author group3
 */

import com.group3.ems.models.Event;
import com.group3.ems.models.Presenter;
import com.group3.ems.models.Session;
import com.group3.ems.services.EventService;
import com.group3.ems.services.PresenterService;
import com.group3.ems.view_models.SessionViewModel;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

public class PresenterController {

    private final PresenterService presenterService;
    private final EventService eventService;

    public PresenterController(PresenterService presenterService, EventService eventService) {
        this.presenterService = Objects.requireNonNull(presenterService);
        this.eventService = Objects.requireNonNull(eventService);
    }

    public List<SessionViewModel> getAssignedSessions(long presenterId) {
        return presenterService.getAssignedSessions(presenterId).stream()
                .map(this::convertToSessionViewModel)
                .collect(Collectors.toList());
    }

    public void uploadMaterial(long sessionId, long presenterId, File file) {
        presenterService.uploadMaterial(sessionId, presenterId, file);
    }

    public java.nio.file.Path exportActivitySummaryToCsv(java.nio.file.Path outputFile, List<String[]> rows, long presenterId) {
        return presenterService.exportActivitySummaryToCsv(outputFile, rows, presenterId);
    }

    public Map<String, Integer> getAudienceStats(long presenterId) {
        return presenterService.getAudienceStats(presenterId);
    }

    public Map<String, Integer> getEventTypeStats(long presenterId) {
        return presenterService.getEventTypeStats(presenterId);
    }

    public Map<String, Integer> getEngagementTrends(long presenterId) {
        return presenterService.getEngagementTrends(presenterId);
    }

    private SessionViewModel convertToSessionViewModel(Session session) {
        // Simple mapping; real world might join Event name
        return new SessionViewModel(
                session.getId(),
                session.getTitle(),
                session.getVenue(),
                session.getStartTime(),
                session.getEndTime(),
                "Event #" + session.getEventId());
    }

    public List<Presenter> getFeaturedPresenters(int limit) {
        return presenterService.findFeaturedPresenters(limit);
    }

    public Optional<Presenter> findById(long presenterId) {
        return presenterService.findById(presenterId);
    }

    public List<Session> getUpcomingSessions(long presenterId) {
        return presenterService.findUpcomingSessions(presenterId, LocalDateTime.now());
    }

    public List<Event> getPastEventsLimited(long presenterId, int limit) {
        return eventService.findEventsForPresenterLimited(presenterId, limit);
    }

    public void updatePresenterProfile(long presenterId, String bio,
            com.group3.ems.models.enums.PresenterRole presenterRole) {
        presenterService.updatePresenterProfile(presenterId, bio, presenterRole);
    }
}