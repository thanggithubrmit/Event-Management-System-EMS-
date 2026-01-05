package com.group3.ems.models;

/**
 * @author group3
 */
import java.time.LocalDateTime;

public class EventImage {
    private long id;
    private long eventId;
    private byte[] imageData;
    private String description;
    private boolean isPrimary;
    private LocalDateTime uploadedAt;

    public EventImage() {
    }

    public EventImage(long id, long eventId, byte[] imageData, String description, boolean isPrimary, LocalDateTime uploadedAt) {
        this.id = id;
        this.eventId = eventId;
        this.imageData = imageData;
        this.description = description;
        this.isPrimary = isPrimary;
        this.uploadedAt = uploadedAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getEventId() {
        return eventId;
    }

    public void setEventId(long eventId) {
        this.eventId = eventId;
    }

    public byte[] getImageData() {
        return imageData;
    }

    public void setImageData(byte[] imageData) {
        this.imageData = imageData;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isPrimary() {
        return isPrimary;
    }

    public void setPrimary(boolean isPrimary) {
        this.isPrimary = isPrimary;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(LocalDateTime uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    // Legacy methods for backward compatibility - deprecated
    /**
     * @deprecated Use getImageData() instead
     */
    @Deprecated
    public byte[] getData() {
        return imageData;
    }

    /**
     * @deprecated Use setImageData() instead
     */
    @Deprecated
    public void setData(byte[] data) {
        this.imageData = data;
    }
}

