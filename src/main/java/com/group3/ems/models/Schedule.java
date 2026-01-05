package com.group3.ems.models;

/**
 * @author group3
 */


import java.time.LocalDateTime;

public class Schedule {
    private long id;
    private long attendeeId;
    private long sessionId;
    private LocalDateTime createdAt;

    public Schedule() {
    }

    public Schedule(long id, long attendeeId, long sessionId, LocalDateTime createdAt) {
        this.id = id;
        this.attendeeId = attendeeId;
        this.sessionId = sessionId;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getAttendeeId() {
        return attendeeId;
    }

    public void setAttendeeId(long attendeeId) {
        this.attendeeId = attendeeId;
    }

    public long getSessionId() {
        return sessionId;
    }

    public void setSessionId(long sessionId) {
        this.sessionId = sessionId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

