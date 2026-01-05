package com.group3.ems.models;

/**
 * @author group3
 */

import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.models.enums.TicketType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Ticket {
    private long id;
    private TicketType type;
    private BigDecimal price;
    private TicketStatus status;
    private long attendeeId;
    private long sessionId;
    private LocalDateTime cancelledAt;
    private TicketQrCode qrCode;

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
        this.cancelledAt = cancelledAt;
        if (qrCodeData != null || usedAt != null) {
            this.qrCode = new TicketQrCode();
            this.qrCode.setTicketId(id);
            this.qrCode.setQrCodeData(qrCodeData);
            this.qrCode.setUsedAt(usedAt);
            this.qrCode.setStatus(status);
        }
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
        return qrCode != null ? qrCode.getQrCodeData() : null;
    }

    public void setQrCodeData(byte[] qrCodeData) {
        if (this.qrCode == null) {
            this.qrCode = new TicketQrCode();
            this.qrCode.setTicketId(this.id);
            this.qrCode.setStatus(this.status);
        }
        this.qrCode.setQrCodeData(qrCodeData);
    }

    public LocalDateTime getUsedAt() {
        return qrCode != null ? qrCode.getUsedAt() : null;
    }

    public void setUsedAt(LocalDateTime usedAt) {
        if (this.qrCode == null) {
            this.qrCode = new TicketQrCode();
            this.qrCode.setTicketId(this.id);
            this.qrCode.setStatus(this.status);
        }
        this.qrCode.setUsedAt(usedAt);
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    public TicketQrCode getQrCode() {
        return qrCode;
    }

    public void setQrCode(TicketQrCode qrCode) {
        this.qrCode = qrCode;
    }
}

