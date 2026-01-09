package com.group3.ems.services;

/**
 * @author group3
 */

import com.group3.ems.models.Event;
import com.group3.ems.models.enums.EventStatus;
import com.group3.ems.models.enums.EventType;
import com.group3.ems.repositories.EventRepository;
import com.group3.ems.models.filters.EventFilter;
import com.group3.ems.utils.ValidationUtil;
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

    // ===== Event Admin support =====
    public long countAllEvents() {
        return eventRepository.countAll();
    }

    public long countUpcomingEvents(LocalDate fromDate) {
        return eventRepository.countUpcoming(fromDate);
    }

    public List<Event> findEventsByAdminFilters(EventType type, EventStatus status) {
        return eventRepository.findByFilters(type, status);
    }

    public List<Event> findEventsByAdminFilters(EventType type, EventStatus status, String searchText) {
        return eventRepository.findByFilters(type, status, searchText);
    }

    public List<EventRepository.EventAdminOverviewRow> findAdminOverviewRows(EventType type, EventStatus status, String searchText) {
        return eventRepository.findAdminOverviewRows(type, status, searchText);
    }

    public Event saveOrUpdateEvent(Event event) {
        validateEvent(event);
        return eventRepository.save(event);
    }

    public void deleteEventsByIds(List<Long> ids) {
        eventRepository.deleteByIds(ids);
    }

    public List<Event> getAllPublicEvents() {
        return findPublicEvents(null, null, null, null, false);
    }

    public List<Event> getAllPublicEventsPaged(int limit, int offset) {
        try {
            return eventRepository.findPublicEventsPaged(null, null, null, null, false, null, limit, offset);
        } catch (Exception ex) {
            LOGGER.error("Failed to load public events page", ex);
            return List.of();
        }
    }

    public List<Event> findPublicEvents(String eventType,
                                        LocalDate startDate,
                                        LocalDate endDate,
                                        String location,
                                        boolean onlyAvailable) {
        try {
            // Definition (service-level rule):
            // "Available Only" means: scheduled events that have at least one session open for registration
            // (remaining capacity, or capacity=0 treated as unlimited). Repository enforces this via SQL aggregation.
            return eventRepository.findPublicEvents(eventType, startDate, endDate, location, onlyAvailable);
        } catch (Exception ex) {
            LOGGER.error("Failed to filter events", ex);
            return List.of();
        }
    }

    public List<Event> searchPublicEvents(EventFilter filter) {
        try {
            if (filter == null) {
                return eventRepository.findPublicEvents(null, null, null, null, false, null);
            }
            return eventRepository.findPublicEvents(
                    filter.eventType(),
                    filter.startDate(),
                    filter.endDate(),
                    filter.location(),
                    filter.onlyAvailable(),
                    filter.searchText()
            );
        } catch (Exception ex) {
            LOGGER.error("Failed to search public events", ex);
            return List.of();
        }
    }

    public List<Event> searchPublicEventsPaged(EventFilter filter, int limit, int offset) {
        try {
            if (filter == null) {
                return eventRepository.findPublicEventsPaged(null, null, null, null, false, null, limit, offset);
            }
            return eventRepository.findPublicEventsPaged(
                    filter.eventType(),
                    filter.startDate(),
                    filter.endDate(),
                    filter.location(),
                    filter.onlyAvailable(),
                    filter.searchText(),
                    limit,
                    offset
            );
        } catch (Exception ex) {
            LOGGER.error("Failed to search public events page", ex);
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
            validateEvent(event);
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
            eventRepository.deleteEvent(id);
        } catch (UnsupportedOperationException unsupported) {
            LOGGER.warn("Delete not supported in visitor mode", unsupported);
        } catch (Exception ex) {
            LOGGER.error("Failed to delete event {}", id, ex);
            throw new RuntimeException("Could not delete event", ex);
        }
    }

    private void validateEvent(Event e) {
        if (e == null) {
            throw validationFailed("event", "is required");
        }
        ValidationUtil.requireLengthBetween("name", e.getName(), 1, 200);
        if (e.getStartDate() == null) {
            throw validationFailed("startDate", "is required");
        }
        if (e.getEndDate() == null) {
            throw validationFailed("endDate", "is required");
        }
        ValidationUtil.requireDateRange("startDate", e.getStartDate(), "endDate", e.getEndDate());
        ValidationUtil.requireLengthBetween("location", e.getLocation(), 1, 200);
        if (e.getStatus() == null) {
            throw validationFailed("status", "is required");
        }
        if (e.getType() == null) {
            throw validationFailed("type", "is required");
        }
        Integer cap = e.getCapacity();
        if (cap != null) {
            ValidationUtil.requireMin("capacity", cap.intValue(), 0);
        }
    }

    private IllegalArgumentException validationFailed(String field, String message) {
        return new IllegalArgumentException("Validation failed: " + field + " - " + message);
    }
}

