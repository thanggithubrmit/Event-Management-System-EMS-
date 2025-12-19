package com.groupX.ems.services;

import com.groupX.ems.models.Schedule;
import com.groupX.ems.repositories.ScheduleRepository;
import com.groupX.ems.repositories.SessionRepository;

import java.util.List;
import java.util.Objects;

/**
 * @author 13
 */
public class ScheduleService {

    private final ScheduleRepository scheduleRepository;
    private final SessionRepository sessionRepository;

    public ScheduleService(ScheduleRepository scheduleRepository, SessionRepository sessionRepository) {
        this.scheduleRepository = Objects.requireNonNull(scheduleRepository);
        this.sessionRepository = Objects.requireNonNull(sessionRepository);
    }

    public List<Schedule> findByPersonId(long personId) {
        // In this schema, schedules are for attendee_id
        return scheduleRepository.findScheduleForAttendee(personId);
    }

    public List<Schedule> findBySessionId(long sessionId) {
        return scheduleRepository.findBySessionId(sessionId);
    }

    public Schedule save(Schedule schedule) {
        throw new UnsupportedOperationException("Direct schedule save not supported; use AttendeeRepository.registerForSession");
    }

    public void delete(long personId, long sessionId) {
        throw new UnsupportedOperationException("Direct schedule delete not supported; use AttendeeRepository.cancelRegistration");
    }

    public boolean hasAttendeeConflict(long attendeeId, java.time.LocalDateTime start, java.time.LocalDateTime end) {
        return sessionRepository.hasAttendeeConflict(attendeeId, start, end);
    }

    public boolean hasPresenterConflict(long presenterId, java.time.LocalDateTime start, java.time.LocalDateTime end) {
        return sessionRepository.hasPresenterConflict(presenterId, start, end);
    }
}

