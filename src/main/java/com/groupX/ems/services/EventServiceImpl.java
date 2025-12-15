package com.groupX.ems.services;

import com.groupX.ems.models.Event;
import com.groupX.ems.models.enums.EventStatus;
import com.groupX.ems.models.enums.EventType;
import com.groupX.ems.repositories.EventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class EventServiceImpl implements EventService {

    private static final Logger LOGGER = LoggerFactory.getLogger(EventServiceImpl.class);
    private final EventRepository eventRepository;

    public EventServiceImpl(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Override
    public Optional<Event> findById(long id) {
        try {
            return eventRepository.findById(id);
        } catch (Exception ex) {
            LOGGER.error("Failed to find event {}", id, ex);
            return Optional.empty();
        }
    }

    @Override
    public List<Event> findAll() {
        try {
            return eventRepository.findAll();
        } catch (Exception ex) {
            LOGGER.error("Failed to load events", ex);
            return List.of();
        }
    }

    @Override
    public List<Event> getAllPublicEvents() {
        return findPublicEvents(null, null, null, null, false);
    }

    @Override
    public List<Event> findPublicEvents(String eventType,
                                        LocalDate startDate,
                                        LocalDate endDate,
                                        String location,
                                        boolean onlyAvailable) {
        try {
            return eventRepository.findPublicEvents(eventType, startDate, endDate, location, onlyAvailable);
        } catch (Exception ex) {
            LOGGER.error("Failed to filter events", ex);
            return List.of();
        }
    }

    @Override
    public Event save(Event event) {
        try {
            return eventRepository.save(event);
        } catch (UnsupportedOperationException unsupported) {
            LOGGER.warn("Save not supported in EventServiceImpl", unsupported);
            return event;
        } catch (Exception ex) {
            LOGGER.error("Failed to save event {}", event.getName(), ex);
            throw new RuntimeException("Could not save event", ex);
        }
    }

    @Override
    public void delete(long id) {
        try {
            eventRepository.delete(id);
        } catch (UnsupportedOperationException unsupported) {
            LOGGER.warn("Delete not supported in EventServiceImpl", unsupported);
        } catch (Exception ex) {
            LOGGER.error("Failed to delete event {}", id, ex);
            throw new RuntimeException("Could not delete event", ex);
        }
    }
}

