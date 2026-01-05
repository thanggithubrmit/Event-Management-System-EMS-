package com.group3.ems.controllers;

/**
 * @author group3
 */

import com.group3.ems.models.Event;
import com.group3.ems.models.Presenter;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public class VisitorControllerAPI {

    private final VisitorController visitorController;

    public VisitorControllerAPI(VisitorController visitorController) {
        this.visitorController = Objects.requireNonNull(visitorController);
    }

    public List<Event> getPublicEvents() {
        return visitorController.getPublicEvents();
    }

    public List<Event> filterEvents(String eventType,
                                    LocalDate startDate,
                                    LocalDate endDate,
                                    String location,
                                    boolean onlyAvailable) {
        return visitorController.filterEvents(eventType, startDate, endDate, location, onlyAvailable);
    }

    public List<Presenter> getPresentersForEvent(long eventId) {
        return visitorController.getPresentersForEvent(eventId);
    }
}

