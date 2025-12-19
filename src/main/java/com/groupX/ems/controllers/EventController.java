package com.groupX.ems.controllers;

/**
 * @author 13
 */

import com.groupX.ems.models.Event;
import com.groupX.ems.models.Presenter;
import com.groupX.ems.models.Session;
import com.groupX.ems.models.filters.EventFilter;
import com.groupX.ems.services.EventService;
import com.groupX.ems.services.PresenterService;
import com.groupX.ems.services.SessionService;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class EventController {

    private final EventService eventService;
    private final SessionService sessionService;
    private final PresenterService presenterService;

    public EventController(EventService eventService, SessionService sessionService, PresenterService presenterService) {
        this.eventService = Objects.requireNonNull(eventService);
        this.sessionService = Objects.requireNonNull(sessionService);
        this.presenterService = Objects.requireNonNull(presenterService);
    }

    public List<Event> loadAllPublicEvents() {
        return eventService.getAllPublicEvents();
    }

    public List<Event> searchPublicEvents(EventFilter filter) {
        return eventService.searchPublicEvents(filter);
    }

    public Optional<Event> getEventById(long eventId) {
        return eventService.findById(eventId);
    }

    public List<Session> getSessionsForEvent(long eventId) {
        return sessionService.findByEventId(eventId);
    }

    public List<Presenter> getPresentersForEvent(long eventId) {
        return presenterService.findPublicPresentersByEventId(eventId);
    }
}


