package com.group3.ems.controllers;

/**
 * @author group3
 */

import com.group3.ems.models.Event;
import com.group3.ems.models.EventImage;
import com.group3.ems.models.Presenter;
import com.group3.ems.models.Session;
import com.group3.ems.models.filters.EventFilter;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class EventControllerAPI {

    private final EventController eventController;

    public EventControllerAPI(EventController eventController) {
        this.eventController = Objects.requireNonNull(eventController);
    }

    public List<Event> loadAllPublicEvents() {
        return eventController.loadAllPublicEvents();
    }

    public List<Event> loadAllPublicEventsPaged(int limit, int offset) {
        return eventController.loadAllPublicEventsPaged(limit, offset);
    }

    public List<Event> searchPublicEvents(EventFilter filter) {
        return eventController.searchPublicEvents(filter);
    }

    public List<Event> searchPublicEventsPaged(EventFilter filter, int limit, int offset) {
        return eventController.searchPublicEventsPaged(filter, limit, offset);
    }

    public Optional<Event> getEventById(long eventId) {
        return eventController.getEventById(eventId);
    }

    public List<Session> getSessionsForEvent(long eventId) {
        return eventController.getSessionsForEvent(eventId);
    }

    public Optional<Session> getSessionById(long sessionId) {
        return eventController.getSessionById(sessionId);
    }

    public List<Presenter> getPresentersForEvent(long eventId) {
        return eventController.getPresentersForEvent(eventId);
    }

    public Optional<byte[]> getEventPrimaryImage(long eventId) {
        return eventController.getEventPrimaryImage(eventId);
    }

    public List<EventImage> getEventImages(long eventId) {
        return eventController.getEventImages(eventId);
    }

    public byte[] getEventImageOrDefault(long eventId) {
        return eventController.getEventImageOrDefault(eventId);
    }
}


