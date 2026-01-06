package com.group3.ems.services;

/**
 * @author group3
 */

import com.group3.ems.models.Event;
import com.group3.ems.models.Session;
import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.models.enums.TicketType;
import com.group3.ems.repositories.EventRepository;
import com.group3.ems.repositories.SessionRepository;
import com.group3.ems.repositories.TicketRepository;
import com.group3.ems.view_models.ReportViewModel;
import com.group3.ems.view_models.reports.EventAdminMvpReportData;
import com.group3.ems.view_models.reports.EventAttendanceRow;
import com.group3.ems.view_models.reports.RegistrationTrendPoint;
import com.group3.ems.view_models.reports.TicketStatusRow;
import com.group3.ems.view_models.reports.TicketTypeRow;
import com.group3.ems.view_models.reports.TicketUsageReport;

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

    public List<EventAttendanceRow> buildEventAttendance(LocalDate from, LocalDate to, Long optionalEventId) {
        List<EventRepository.EventAttendanceAggRow> rows = eventRepository.findEventAttendance(from, to, optionalEventId);
        return rows.stream()
                .map(r -> {
                    long capacity = r.totalCapacity();
                    long count = r.attendeeCount();
                    double occ = capacity > 0 ? ((double) count / (double) capacity) * 100.0 : 0.0;
                    return new EventAttendanceRow(r.eventId(), safe(r.eventName()), count, capacity, round2(occ));
                })
                .toList();
    }

    public TicketUsageReport buildTicketUsage(LocalDate from, LocalDate to, Long optionalEventId) {
        List<TicketRepository.CountByStatusRow> byStatus = ticketRepository.countByStatus(from, to, optionalEventId);
        List<TicketRepository.CountByTypeRow> byType = ticketRepository.countByType(from, to, optionalEventId);

        long total = 0;
        List<TicketStatusRow> statusRows = new ArrayList<>();
        for (TicketRepository.CountByStatusRow r : byStatus) {
            String status = r.status() != null ? r.status().name() : "";
            statusRows.add(new TicketStatusRow(status, r.count()));
            total += r.count();
        }

        List<TicketTypeRow> typeRows = new ArrayList<>();
        for (TicketRepository.CountByTypeRow r : byType) {
            String type = r.type() != null ? r.type().name() : "";
            typeRows.add(new TicketTypeRow(type, r.count()));
        }

        // Ensure consistent ordering (use enum order) for nicer charts
        statusRows = orderTicketStatusRows(statusRows);
        typeRows = orderTicketTypeRows(typeRows);

        return new TicketUsageReport(statusRows, typeRows, total);
    }

    public List<RegistrationTrendPoint> buildRegistrationTrends(LocalDate from, LocalDate to, Long optionalEventId) {
        // Default to last 30 days if no range provided
        LocalDate end = to != null ? to : LocalDate.now();
        LocalDate start = from != null ? from : end.minusDays(29);
        if (start.isAfter(end)) {
            LocalDate tmp = start;
            start = end;
            end = tmp;
        }

        List<TicketRepository.RegistrationsPerDayRow> raw = ticketRepository.countRegistrationsPerDay(start, end, optionalEventId);
        Map<LocalDate, Long> map = raw.stream()
                .collect(java.util.stream.Collectors.toMap(TicketRepository.RegistrationsPerDayRow::day, TicketRepository.RegistrationsPerDayRow::registrations, (a, b) -> a));

        List<RegistrationTrendPoint> out = new ArrayList<>();
        LocalDate d = start;
        while (!d.isAfter(end)) {
            long cnt = map.getOrDefault(d, 0L);
            out.add(new RegistrationTrendPoint(d, (int) Math.min(Integer.MAX_VALUE, cnt)));
            d = d.plusDays(1);
        }
        return out;
    }

    public EventAdminMvpReportData buildEventAdminMvp(LocalDate from, LocalDate to, Long optionalEventId) {
        // Normalize range (also applied to trend fill)
        LocalDate end = to != null ? to : LocalDate.now();
        LocalDate start = from != null ? from : end.minusDays(29);
        if (start.isAfter(end)) {
            LocalDate tmp = start;
            start = end;
            end = tmp;
        }

        List<EventAttendanceRow> attendance = buildEventAttendance(start, end, optionalEventId);
        TicketUsageReport usage = buildTicketUsage(start, end, optionalEventId);
        List<RegistrationTrendPoint> trends = buildRegistrationTrends(start, end, optionalEventId);

        long totalActiveRegistrations = attendance.stream().mapToLong(EventAttendanceRow::attendeeCount).sum();
        double avgOcc = attendance.isEmpty() ? 0.0 : attendance.stream().mapToDouble(EventAttendanceRow::occupancyPercent).average().orElse(0.0);

        LocalDate peakDay = null;
        int peakCount = 0;
        for (RegistrationTrendPoint p : trends) {
            if (p.registrations() > peakCount) {
                peakCount = p.registrations();
                peakDay = p.day();
            }
        }

        return new EventAdminMvpReportData(
                start,
                end,
                optionalEventId,
                attendance,
                usage,
                trends,
                totalActiveRegistrations,
                round2(avgOcc),
                peakDay,
                peakCount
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

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private List<TicketStatusRow> orderTicketStatusRows(List<TicketStatusRow> rows) {
        if (rows == null || rows.isEmpty()) return List.of();
        java.util.Map<String, Long> map = new java.util.HashMap<>();
        for (TicketStatusRow r : rows) {
            map.put(r.status(), r.count());
        }
        List<String> order = List.of(TicketStatus.ACTIVE.name(), TicketStatus.USED.name(), TicketStatus.CANCELLED.name());
        List<TicketStatusRow> out = new ArrayList<>();
        for (String s : order) {
            if (map.containsKey(s)) out.add(new TicketStatusRow(s, map.get(s)));
        }
        // Include any unknown statuses at end
        for (TicketStatusRow r : rows) {
            if (!order.contains(r.status())) out.add(r);
        }
        return out;
    }

    private List<TicketTypeRow> orderTicketTypeRows(List<TicketTypeRow> rows) {
        if (rows == null || rows.isEmpty()) return List.of();
        java.util.Map<String, Long> map = new java.util.HashMap<>();
        for (TicketTypeRow r : rows) {
            map.put(r.type(), r.count());
        }
        List<String> order = List.of(
                TicketType.STANDARD.name(),
                TicketType.VIP.name(),
                TicketType.STUDENT.name(),
                TicketType.FREE.name(),
                TicketType.OTHER.name()
        );
        List<TicketTypeRow> out = new ArrayList<>();
        for (String t : order) {
            if (map.containsKey(t)) out.add(new TicketTypeRow(t, map.get(t)));
        }
        for (TicketTypeRow r : rows) {
            if (!order.contains(r.type())) out.add(r);
        }
        return out;
    }

    private String dateRange(LocalDate start, LocalDate end) {
        String s = start != null ? start.toString() : "";
        String e = end != null ? end.toString() : "";
        return s + " - " + e;
    }
}

