package com.group3.ems.models;

/**
 * @author group3
 */


import java.time.LocalDateTime;

public class AuditLog {
    private long id;
    private long actorPersonId;
    private String actionType;
    private String entityType;
    private long entityId;
    private String details;
    private LocalDateTime createdAt;

    public AuditLog() {
    }

    public AuditLog(long id, long actorPersonId, String actionType, String entityType, long entityId, String details,
                    LocalDateTime createdAt) {
        this.id = id;
        this.actorPersonId = actorPersonId;
        this.actionType = actionType;
        this.entityType = entityType;
        this.entityId = entityId;
        this.details = details;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getActorPersonId() {
        return actorPersonId;
    }

    public void setActorPersonId(long actorPersonId) {
        this.actorPersonId = actorPersonId;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public String getEntityType() {
        return entityType;
    }

    public void setEntityType(String entityType) {
        this.entityType = entityType;
    }

    public long getEntityId() {
        return entityId;
    }

    public void setEntityId(long entityId) {
        this.entityId = entityId;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

