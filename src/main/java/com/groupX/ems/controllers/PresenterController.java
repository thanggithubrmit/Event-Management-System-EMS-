package com.groupX.ems.controllers;

/**
 * @author 13
 */

import com.groupX.ems.models.Event;
import com.groupX.ems.models.Presenter;
import com.groupX.ems.models.Session;
import com.groupX.ems.services.EventService;
import com.groupX.ems.services.PresenterService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class PresenterController {

    private final PresenterService presenterService;
    private final EventService eventService;

    public PresenterController(PresenterService presenterService, EventService eventService) {
        this.presenterService = Objects.requireNonNull(presenterService);
        this.eventService = Objects.requireNonNull(eventService);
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

    public void updatePresenterProfile(long presenterId, String bio, com.groupX.ems.models.enums.PresenterRole presenterRole) {
        presenterService.updatePresenterProfile(presenterId, bio, presenterRole);
    }
}

