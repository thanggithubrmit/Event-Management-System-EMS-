package com.group3.ems.controllers;

/**
 * @author group3
 */

import com.group3.ems.models.Event;
import com.group3.ems.models.Presenter;
import com.group3.ems.models.Session;
import com.group3.ems.models.enums.PresenterRole;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class PresenterControllerAPI {

    private final PresenterController presenterController;

    public PresenterControllerAPI(PresenterController presenterController) {
        this.presenterController = Objects.requireNonNull(presenterController);
    }

    public List<Presenter> getFeaturedPresenters(int limit) {
        return presenterController.getFeaturedPresenters(limit);
    }

    public Optional<Presenter> findById(long presenterId) {
        return presenterController.findById(presenterId);
    }

    public List<Session> getUpcomingSessions(long presenterId) {
        return presenterController.getUpcomingSessions(presenterId);
    }

    public List<Event> getPastEventsLimited(long presenterId, int limit) {
        return presenterController.getPastEventsLimited(presenterId, limit);
    }

    public boolean updatePresenterProfile(long presenterId, String bio, PresenterRole presenterRole) {
        try {
            presenterController.updatePresenterProfile(presenterId, bio, presenterRole);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}


