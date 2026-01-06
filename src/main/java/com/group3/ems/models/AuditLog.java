package com.group3.ems.models;

/**
 * @author group3
 */


import java.time.LocalDateTime;

public class AuditLog {
    private long id;
    private Long actorPersonId;
    private String actionType;
    private String entityType;
    private Long entityId;
    private String details;
    private LocalDateTime createdAt;

    public AuditLog() {
    }

    public AuditLog(long id, Long actorPersonId, String actionType, String entityType, Long entityId, String details,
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

    public Long getActorPersonId() {
        return actorPersonId;
    }

    public void setActorPersonId(Long actorPersonId) {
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

    public Long getEntityId() {
        return entityId;
    }

    public void setEntityId(Long entityId) {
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

