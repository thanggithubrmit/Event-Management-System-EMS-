package com.group3.ems.services;

/**
 * @author group3
 */

import com.group3.ems.models.Event;
import com.group3.ems.models.Session;
import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.repositories.EventRepository;
import com.group3.ems.repositories.SessionRepository;
import com.group3.ems.repositories.TicketRepository;
import com.group3.ems.view_models.ReportViewModel;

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

    public List<ReportRow> buildRegistrationTrendsReport(Long eventId, LocalDate from, LocalDate to) {
        List<TicketRepository.RegistrationTrendRow> trends = ticketRepository.findRegistrationTrends(eventId, from, to);
        List<ReportRow> rows = new ArrayList<>();
        for (TicketRepository.RegistrationTrendRow trend : trends) {
            rows.add(new ReportRow(
                    trend.periodDate() != null ? trend.periodDate().toString() : "",
                    String.valueOf(trend.registrationsCount()),
                    "Attendees: " + trend.uniqueAttendeesCount() + ", Events: " + trend.eventsCount()
            ));
        }
        if (rows.isEmpty()) {
            rows.add(new ReportRow("No data", "", ""));
        }
        return rows;
    }

    public List<ReportRow> buildEventTypeSummaryReport(LocalDate from, LocalDate to) {
        List<EventRepository.EventTypeSummaryRow> summaries = eventRepository.findEventTypeSummary(from, to);
        List<ReportRow> rows = new ArrayList<>();
        for (EventRepository.EventTypeSummaryRow summary : summaries) {
            // Calculate average occupancy percent for this event type
            double avgOccupancy = calculateAvgOccupancyForEventType(summary.eventType(), from, to);
            rows.add(new ReportRow(
                    summary.eventType().name(),
                    "Events: " + summary.eventCount() + ", Registrations: " + summary.totalRegistrations(),
                    String.format("Avg Occupancy: %.2f%%", avgOccupancy)
            ));
        }
        if (rows.isEmpty()) {
            rows.add(new ReportRow("No data", "", ""));
        }
        return rows;
    }

    private double calculateAvgOccupancyForEventType(com.group3.ems.models.enums.EventType eventType, LocalDate from, LocalDate to) {
        List<Event> events = eventRepository.findByFilters(eventType, null);
        events = events.stream()
                .filter(e -> (from == null || e.getStartDate() == null || !e.getStartDate().isBefore(from)))
                .filter(e -> (to == null || e.getStartDate() == null || !e.getStartDate().isAfter(to)))
                .toList();

        if (events.isEmpty()) {
            return 0.0;
        }

        double totalOccupancy = 0.0;
        int sessionsWithCapacity = 0;

        for (Event event : events) {
            List<Session> sessions = sessionRepository.findByEventId(event.getId());
            Map<Long, Integer> registeredMap = ticketRepository.countRegisteredBySessionIds(
                    sessions.stream().map(Session::getId).toList()
            );

            for (Session session : sessions) {
                if (session.getCapacity() > 0) {
                    int registered = registeredMap.getOrDefault(session.getId(), 0);
                    double occupancy = (double) registered / (double) session.getCapacity() * 100.0;
                    totalOccupancy += occupancy;
                    sessionsWithCapacity++;
                }
            }
        }

        return sessionsWithCapacity > 0 ? totalOccupancy / sessionsWithCapacity : 0.0;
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

