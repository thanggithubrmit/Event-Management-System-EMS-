package com.group3.ems.models;

/**
 * @author group3
 */
import com.group3.ems.models.enums.NotificationType;
import java.time.LocalDateTime;

public class Notification {
    private long id;
    private long recipientId;
    private String title;
    private String message;
    private NotificationType type;
    private boolean read;
    private LocalDateTime createdAt;
    private String relatedEntityType;
    private Long relatedEntityId;

    public Notification() {
    }

    public Notification(long id, long recipientId, String title, String message, NotificationType type, 
                       boolean read, LocalDateTime createdAt, String relatedEntityType, Long relatedEntityId) {
        this.id = id;
        this.recipientId = recipientId;
        this.title = title;
        this.message = message;
        this.type = type;
        this.read = read;
        this.createdAt = createdAt;
        this.relatedEntityType = relatedEntityType;
        this.relatedEntityId = relatedEntityId;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getRecipientId() {
        return recipientId;
    }

    public void setRecipientId(long recipientId) {
        this.recipientId = recipientId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public NotificationType getType() {
        return type;
    }

    public void setType(NotificationType type) {
        this.type = type;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getRelatedEntityType() {
        return relatedEntityType;
    }

    public void setRelatedEntityType(String relatedEntityType) {
        this.relatedEntityType = relatedEntityType;
    }

    public Long getRelatedEntityId() {
        return relatedEntityId;
    }

    public void setRelatedEntityId(Long relatedEntityId) {
        this.relatedEntityId = relatedEntityId;
    }

    // Legacy methods for backward compatibility - deprecated
    /**
     * @deprecated Use getRecipientId() instead
     */
    @Deprecated
    public long getPersonId() {
        return recipientId;
    }

    /**
     * @deprecated Use setRecipientId() instead
     */
    @Deprecated
    public void setPersonId(long personId) {
        this.recipientId = personId;
    }
}

