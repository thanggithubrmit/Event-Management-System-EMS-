package com.groupX.ems.view_models;

/**
 * @author 13
 */

public record SystemOverviewMetrics(
        long totalUsers,
        long attendeesCount,
        long presentersCount,
        long eventAdminsCount,
        long systemAdminsCount,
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

