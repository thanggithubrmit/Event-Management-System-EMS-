package com.groupX.ems.services;

import com.groupX.ems.models.Presenter;
import com.groupX.ems.repositories.PresenterRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class PresenterServiceImpl implements PresenterService {

    private static final Logger LOGGER = LoggerFactory.getLogger(PresenterServiceImpl.class);
    private final PresenterRepository presenterRepository;

    public PresenterServiceImpl(PresenterRepository presenterRepository) {
        this.presenterRepository = presenterRepository;
    }

    @Override
    public List<Presenter> findPublicPresentersByEventId(long eventId) {
        try {
            if (presenterRepository != null) {
                return presenterRepository.findByEventId(eventId);
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load presenters for event {}", eventId, e);
        }
        return List.of();
    }
}

