package com.group3.ems.controllers;

/**
 * @author group3
 */

import com.group3.ems.models.Event;
import com.group3.ems.models.Presenter;
import com.group3.ems.services.EventService;
import com.group3.ems.services.PresenterService;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public class VisitorController {

    private final EventService eventService;
    private final PresenterService presenterService;

    public VisitorController(EventService eventService, PresenterService presenterService) {
        this.eventService = Objects.requireNonNull(eventService);
        this.presenterService = Objects.requireNonNull(presenterService);
    }

    public List<Event> getPublicEvents() {
        return eventService.getAllPublicEvents();
    }

    public List<Event> filterEvents(String eventType,
                                    LocalDate startDate,
                                    LocalDate endDate,
                                    String location,
                                    boolean onlyAvailable) {
        return eventService.findPublicEvents(eventType, startDate, endDate, location, onlyAvailable);
    }

    public List<Presenter> getPresentersForEvent(long eventId) {
        return presenterService.findPublicPresentersByEventId(eventId);
    }
}
