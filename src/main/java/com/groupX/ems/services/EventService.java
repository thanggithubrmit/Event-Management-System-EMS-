package com.groupX.ems.services;

/**
 * @author 13
 */

import com.groupX.ems.models.Event;
import com.groupX.ems.repositories.EventRepository;
import com.groupX.ems.models.filters.EventFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class EventService {

    private static final Logger LOGGER = LoggerFactory.getLogger(EventService.class);
    private final EventRepository eventRepository;

    public EventService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    public Optional<Event> findById(long id) {
        try {
            return eventRepository.findById(id);
        } catch (Exception ex) {
            LOGGER.error("Failed to find event {}", id, ex);
            return Optional.empty();
        }
    }

    public List<Event> findAll() {
        try {
            return eventRepository.findAll();
        } catch (Exception ex) {
            LOGGER.error("Failed to load events", ex);
            return List.of();
        }
    }

    public List<Event> getAllPublicEvents() {
        return findPublicEvents(null, null, null, null, false);
    }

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

    public List<Event> searchPublicEvents(EventFilter filter) {
        try {
            return eventRepository.findPublicEventsByFilter(filter);
        } catch (Exception ex) {
            LOGGER.error("Failed to search public events", ex);
            return List.of();
        }
    }

    public List<Event> findEventsForPresenterLimited(long presenterId, int limit) {
        List<Event> events = eventRepository.findEventsForPresenter(presenterId);
        if (limit <= 0 || events.isEmpty()) {
            return List.of();
        }
        return events.subList(0, Math.min(limit, events.size()));
    }

    public Event save(Event event) {
        try {
            return eventRepository.save(event);
        } catch (UnsupportedOperationException unsupported) {
            LOGGER.warn("Save not supported in visitor mode", unsupported);
            return event;
        } catch (Exception ex) {
            LOGGER.error("Failed to save event {}", event.getName(), ex);
            throw new RuntimeException("Could not save event", ex);
        }
    }

    public void delete(long id) {
        try {
            eventRepository.delete(id);
        } catch (UnsupportedOperationException unsupported) {
            LOGGER.warn("Delete not supported in visitor mode", unsupported);
        } catch (Exception ex) {
            LOGGER.error("Failed to delete event {}", id, ex);
            throw new RuntimeException("Could not delete event", ex);
        }
    }
}

