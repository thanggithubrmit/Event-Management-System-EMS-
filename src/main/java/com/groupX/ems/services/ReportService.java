package com.groupX.ems.services;

/**
 * @author 13
 */

import com.groupX.ems.models.Event;
import com.groupX.ems.models.Session;
import com.groupX.ems.models.enums.TicketStatus;
import com.groupX.ems.repositories.EventRepository;
import com.groupX.ems.repositories.SessionRepository;
import com.groupX.ems.repositories.TicketRepository;
import com.groupX.ems.view_models.ReportViewModel;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class ReportService {

    private final EventRepository eventRepository;
    private final SessionRepository sessionRepository;
    private final TicketRepository ticketRepository;

    public ReportService(EventRepository eventRepository,
                         SessionRepository sessionRepository,
                         TicketRepository ticketRepository) {
        this.eventRepository = Objects.requireNonNull(eventRepository);
        this.sessionRepository = Objects.requireNonNull(sessionRepository);
        this.ticketRepository = Objects.requireNonNull(ticketRepository);
    }

    public List<ReportViewModel> generateReports() {
        // Minimal summary reports (extend later for UI)
        int totalEvents = eventRepository.findAllEvents().size();
        int totalSessions = sessionRepository.findAll().size();
        int totalTickets = ticketRepository.findAll().size();

        return List.of(
                new ReportViewModel("System Summary",
                        "Events: " + totalEvents
                                + "\nSessions: " + totalSessions
                                + "\nTickets: " + totalTickets)
        );
    }

    public List<ReportRow> buildEventAttendanceReport(Long eventId, LocalDate from, LocalDate to) {
        List<ReportRow> rows = new ArrayList<>();
        List<Event> events = eventId != null
                ? eventRepository.findById(eventId).map(List::of).orElse(List.of())
                : eventRepository.findAllEvents();

        for (Event e : events) {
            if (from != null && e.getStartDate() != null && e.getStartDate().isBefore(from)) continue;
            if (to != null && e.getEndDate() != null && e.getEndDate().isAfter(to)) continue;
            int attendees = eventRepository.countAttendeesForEvent(e.getId());
            rows.add(new ReportRow(
                    safe(e.getName()),
                    String.valueOf(attendees),
                    dateRange(e.getStartDate(), e.getEndDate())
            ));
        }
        if (rows.isEmpty()) {
            rows.add(new ReportRow("No data", "", ""));
        }
        return rows;
    }

    public List<ReportRow> buildSessionOccupancyReport(Long eventId, LocalDate from, LocalDate to) {
        if (eventId == null) {
            return List.of(new ReportRow("Select an event", "", ""));
        }
        List<Session> sessions = sessionRepository.findByEventId(eventId);
        Map<Long, Integer> registeredMap = ticketRepository.countRegisteredBySessionIds(
                sessions.stream().map(Session::getId).toList()
        );

        List<ReportRow> rows = new ArrayList<>();
        for (Session s : sessions) {
            if (from != null && s.getStartTime() != null && s.getStartTime().toLocalDate().isBefore(from)) continue;
            if (to != null && s.getStartTime() != null && s.getStartTime().toLocalDate().isAfter(to)) continue;

            int registered = registeredMap.getOrDefault(s.getId(), 0);
            int capacity = s.getCapacity();
            int available = Math.max(0, capacity - registered);
            rows.add(new ReportRow(
                    safe(s.getTitle()),
                    registered + " / " + capacity,
                    "Available: " + available
            ));
        }
        if (rows.isEmpty()) {
            rows.add(new ReportRow("No data", "", ""));
        }
        return rows;
    }

    public List<ReportRow> buildTicketUsageReport(Long eventId, LocalDate from, LocalDate to) {
        Map<TicketStatus, Integer> byStatus = (eventId != null)
                ? eventRepository.countTicketsByStatusForEvent(eventId)
                : ticketRepository.countAllTicketsByStatus();

        List<ReportRow> rows = new ArrayList<>();
        for (Map.Entry<TicketStatus, Integer> e : byStatus.entrySet()) {
            rows.add(new ReportRow(e.getKey().name(), String.valueOf(e.getValue()), ""));
        }
        if (rows.isEmpty()) {
            rows.add(new ReportRow("No data", "", ""));
        }
        return rows;
    }

    public record ReportRow(String column1, String column2, String column3) {
    }

    private String safe(String v) {
        return v == null ? "" : v;
    }

    private String dateRange(LocalDate start, LocalDate end) {
        String s = start != null ? start.toString() : "";
        String e = end != null ? end.toString() : "";
        return s + " - " + e;
    }
}

