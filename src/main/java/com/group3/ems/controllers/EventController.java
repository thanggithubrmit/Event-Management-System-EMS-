package com.group3.ems.controllers;

/**
 * @author group3
 */

import com.group3.ems.models.Event;
import com.group3.ems.models.EventImage;
import com.group3.ems.models.Presenter;
import com.group3.ems.models.Session;
import com.group3.ems.models.filters.EventFilter;
import com.group3.ems.services.EventImageService;
import com.group3.ems.services.EventService;
import com.group3.ems.services.PresenterService;
import com.group3.ems.services.SessionService;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class EventController {

    private final EventService eventService;
    private final SessionService sessionService;
    private final PresenterService presenterService;
    private final EventImageService eventImageService;

    public EventController(EventService eventService, SessionService sessionService, PresenterService presenterService,
                          EventImageService eventImageService) {
        this.eventService = Objects.requireNonNull(eventService);
        this.sessionService = Objects.requireNonNull(sessionService);
        this.presenterService = Objects.requireNonNull(presenterService);
        this.eventImageService = Objects.requireNonNull(eventImageService);
    }

    public List<Event> loadAllPublicEvents() {
        return eventService.getAllPublicEvents();
    }

    public List<Event> loadAllPublicEventsPaged(int limit, int offset) {
        return eventService.getAllPublicEventsPaged(limit, offset);
    }

    public List<Event> searchPublicEvents(EventFilter filter) {
        return eventService.searchPublicEvents(filter);
    }

    public List<Event> searchPublicEventsPaged(EventFilter filter, int limit, int offset) {
        return eventService.searchPublicEventsPaged(filter, limit, offset);
    }

    public Optional<Event> getEventById(long eventId) {
        return eventService.findById(eventId);
    }

    public List<Session> getSessionsForEvent(long eventId) {
        return sessionService.findByEventId(eventId);
    }

    public Optional<Session> getSessionById(long sessionId) {
        return sessionService.findById(sessionId);
    }

    public List<Presenter> getPresentersForEvent(long eventId) {
        return presenterService.findPublicPresentersByEventId(eventId);
    }

    public Optional<byte[]> getEventPrimaryImage(long eventId) {
        return eventImageService.getPrimaryImageData(eventId);
    }

    public List<EventImage> getEventImages(long eventId) {
        return eventImageService.getAllImages(eventId);
    }

    public byte[] getEventImageOrDefault(long eventId) {
        return eventImageService.getEventImageOrDefault(eventId);
    }
}


