package com.group3.ems.view_models;

/**
 * @author group3
 */

public record SystemOverviewMetrics(
        long totalUsers,
        long attendeesCount,
        long presentersCount,
        long eventAdminsCount,
        long systemAdminsCount,
        long totalSessions,
        long totalEvents,
        long scheduledEvents,
        long ongoingEvents,
        long completedEvents,
        long cancelledEvents,
        long totalTickets,
        long activeTickets,
        long usedTickets,
        long cancelledTickets
) {
}

