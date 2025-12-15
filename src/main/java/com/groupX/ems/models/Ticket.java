package com.groupX.ems.models;

import com.groupX.ems.models.enums.TicketStatus;
import com.groupX.ems.models.enums.TicketType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Ticket {
    private long id;
    private TicketType type;
    private BigDecimal price;
    private TicketStatus status;
    private long attendeeId;
    private long sessionId;
    private byte[] qrCodeData;
    private LocalDateTime usedAt;
    private LocalDateTime cancelledAt;

    public Ticket() {
    }

    public Ticket(long id, TicketType type, BigDecimal price, TicketStatus status,
                  long attendeeId, long sessionId, byte[] qrCodeData,
                  LocalDateTime usedAt, LocalDateTime cancelledAt) {
        this.id = id;
        this.type = type;
        this.price = price;
        this.status = status;
        this.attendeeId = attendeeId;
        this.sessionId = sessionId;
        this.qrCodeData = qrCodeData;
        this.usedAt = usedAt;
        this.cancelledAt = cancelledAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public TicketType getType() {
        return type;
    }

    public void setType(TicketType type) {
        this.type = type;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public void setStatus(TicketStatus status) {
        this.status = status;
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

    public byte[] getQrCodeData() {
        return qrCodeData;
    }

    public void setQrCodeData(byte[] qrCodeData) {
        this.qrCodeData = qrCodeData;
    }

    public LocalDateTime getUsedAt() {
        return usedAt;
    }

    public void setUsedAt(LocalDateTime usedAt) {
        this.usedAt = usedAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }
}

