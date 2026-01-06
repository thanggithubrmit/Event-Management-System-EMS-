package com.group3.ems.view_models;

/**
 * @author group3
 */

import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.models.enums.TicketType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class TicketViewModel {
    private long id;
    private String ticketCode;
    private TicketType type;
    private TicketStatus status;
    private BigDecimal price;
    private String attendeeName;
    private String eventName;
    private String sessionTitle;
    private String registrationDate;
    private String sessionTimeRange;
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    public TicketViewModel() {
    }

    public TicketViewModel(long id, String ticketCode, TicketType type, TicketStatus status, BigDecimal price) {
        this.id = id;
        this.ticketCode = ticketCode;
        this.type = type;
        this.status = status;
        this.price = price;
    }

    public TicketViewModel(long id, String ticketCode, TicketType type, TicketStatus status, BigDecimal price,
            String sessionTitle, LocalDateTime startTime, LocalDateTime endTime) {
        this.id = id;
        this.ticketCode = ticketCode;
        this.type = type;
        this.status = status;
        this.price = price;
        this.sessionTitle = sessionTitle;
        this.sessionTimeRange = formatTimeRange(startTime, endTime);
    }

    private String formatTimeRange(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null)
            return "N/A";
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        return start.format(formatter) + " - " + end.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    public TicketViewModel(long id,
            String attendeeName,
            String eventName,
            String sessionTitle,
            TicketStatus status,
            String registrationDate) {
        this.id = id;
        this.attendeeName = attendeeName;
        this.eventName = eventName;
        this.sessionTitle = sessionTitle;
        this.status = status;
        this.registrationDate = registrationDate;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTicketCode() {
        return ticketCode;
    }

    public void setTicketCode(String ticketCode) {
        this.ticketCode = ticketCode;
    }

    public TicketType getType() {
        return type;
    }

    public void setType(TicketType type) {
        this.type = type;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public void setStatus(TicketStatus status) {
        this.status = status;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getAttendeeName() {
        return attendeeName;
    }

    public void setAttendeeName(String attendeeName) {
        this.attendeeName = attendeeName;
    }

    public String getEventName() {
        return eventName;
    }

    public void setEventName(String eventName) {
        this.eventName = eventName;
    }

    public String getSessionTitle() {
        return sessionTitle;
    }

    public void setSessionTitle(String sessionTitle) {
        this.sessionTitle = sessionTitle;
    }

    public String getRegistrationDate() {
        return registrationDate;
    }

    public void setRegistrationDate(String registrationDate) {
        this.registrationDate = registrationDate;
    }

    public String getSessionTimeRange() {
        return sessionTimeRange;
    }

    public void setSessionTimeRange(String sessionTimeRange) {
        this.sessionTimeRange = sessionTimeRange;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }
}
