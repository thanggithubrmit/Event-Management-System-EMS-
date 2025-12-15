package com.groupX.ems.services;

import com.groupX.ems.models.Event;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class EventServiceImplTest {

    private final EventServiceImpl service = new EventServiceImpl();

    @Test
    void getAllPublicEvents_returnsStubbedEvents() {
        List<Event> events = service.getAllPublicEvents();

        assertEquals(3, events.size(), "Expected 3 stub events");
        Set<String> names = events.stream().map(Event::getName).collect(Collectors.toSet());
        assertFalse(names.isEmpty());
    }

    @Test
    void findAllDelegatesToPublicEvents() {
        List<Event> all = service.findAll();
        assertEquals(service.getAllPublicEvents().size(), all.size(), "findAll should return all public events");
        Set<String> names = all.stream().map(Event::getName).collect(Collectors.toSet());
        assertEquals(3, names.size(), "Should contain three event names");
    }

    @Test
    void logAllPublicEvents() {
        List<Event> events = service.getAllPublicEvents();
        events.forEach(e -> System.out.printf(
                "Event[id=%d, name=%s, type=%s, location=%s]%n",
                e.getId(), e.getName(), e.getType(), e.getLocation()));
        assertFalse(events.isEmpty(), "Events should not be empty");
    }
}

