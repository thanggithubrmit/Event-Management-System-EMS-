package com.group3.ems.models;

/**
 * @author group3
 */

import com.group3.ems.models.enums.TicketStatus;

import java.time.LocalDateTime;

/**
 * Domain model aligned with setup.sql table: ticket_qr_codes.
 */
public class TicketQrCode {

    private long id;
    private long ticketId;
    private byte[] qrCodeData;
    private String codeString;
    private TicketStatus status;
    private LocalDateTime expiresAt;
    private LocalDateTime usedAt;
    private LocalDateTime createdAt;

    public TicketQrCode() {
    }

    public TicketQrCode(long id,
                        long ticketId,
                        byte[] qrCodeData,
                        String codeString,
                        TicketStatus status,
                        LocalDateTime expiresAt,
                        LocalDateTime usedAt,
                        LocalDateTime createdAt) {
        this.id = id;
        this.ticketId = ticketId;
        this.qrCodeData = qrCodeData;
        this.codeString = codeString;
        this.status = status;
        this.expiresAt = expiresAt;
        this.usedAt = usedAt;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getTicketId() {
        return ticketId;
    }

    public void setTicketId(long ticketId) {
        this.ticketId = ticketId;
    }

    public byte[] getQrCodeData() {
        return qrCodeData;
    }

    public void setQrCodeData(byte[] qrCodeData) {
        this.qrCodeData = qrCodeData;
    }

    public String getCodeString() {
        return codeString;
    }

    public void setCodeString(String codeString) {
        this.codeString = codeString;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public void setStatus(TicketStatus status) {
        this.status = status;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public LocalDateTime getUsedAt() {
        return usedAt;
    }

    public void setUsedAt(LocalDateTime usedAt) {
        this.usedAt = usedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}


