package com.groupX.ems.services;

/**
 * @author 13
 */

import com.groupX.ems.models.Presenter;
import com.groupX.ems.repositories.PresenterRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

public class PresenterService {

    private static final Logger LOGGER = LoggerFactory.getLogger(PresenterService.class);
    private final PresenterRepository presenterRepository;

    public PresenterService(PresenterRepository presenterRepository) {
        this.presenterRepository = Objects.requireNonNull(presenterRepository);
    }

    public List<Presenter> findPublicPresentersByEventId(long eventId) {
        try {
            return presenterRepository.findByEventId(eventId);
        } catch (Exception e) {
            LOGGER.error("Failed to load presenters for event {}", eventId, e);
            return List.of();
        }
    }
}

