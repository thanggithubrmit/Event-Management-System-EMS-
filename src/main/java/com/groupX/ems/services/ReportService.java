package com.groupX.ems.services;

import com.groupX.ems.view_models.ReportViewModel;
import com.groupX.ems.repositories.EventRepository;
import com.groupX.ems.repositories.TicketRepository;
import com.groupX.ems.repositories.SessionRepository;
import com.groupX.ems.repositories.PersonRepository;

import java.util.List;
import java.util.Objects;

/**
 * @author 13
 */
public class ReportService {

    private final EventRepository eventRepository;
    private final SessionRepository sessionRepository;
    private final TicketRepository ticketRepository;
    private final PersonRepository personRepository;

    public ReportService(EventRepository eventRepository,
                         SessionRepository sessionRepository,
                         TicketRepository ticketRepository,
                         PersonRepository personRepository) {
        this.eventRepository = Objects.requireNonNull(eventRepository);
        this.sessionRepository = Objects.requireNonNull(sessionRepository);
        this.ticketRepository = Objects.requireNonNull(ticketRepository);
        this.personRepository = Objects.requireNonNull(personRepository);
    }

    public List<ReportViewModel> generateReports() {
        // Minimal summary reports (extend later for UI)
        int totalEvents = eventRepository.findAllEvents().size();
        int totalSessions = sessionRepository.findAll().size();
        int totalUsers = personRepository.findAll().size();
        int totalTickets = ticketRepository.findAll().size();

        return List.of(
                new ReportViewModel("System Summary",
                        "Events: " + totalEvents
                                + "\nSessions: " + totalSessions
                                + "\nUsers: " + totalUsers
                                + "\nTickets: " + totalTickets)
        );
    }
}

