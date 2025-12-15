package com.groupX.ems.controllers;

/**
 * @author 13
 */

import com.groupX.ems.models.Event;
import com.groupX.ems.models.Presenter;
import com.groupX.ems.services.EventService;
import com.groupX.ems.services.PresenterService;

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
