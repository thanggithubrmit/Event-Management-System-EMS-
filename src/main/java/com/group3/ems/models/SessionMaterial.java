package com.group3.ems.models;

/**
 * @author group3
 */


public class SessionMaterial {
    private long id;
    private long sessionId;
    private long uploadedBy;
    private String fileName;
    private String mimeType;
    private byte[] fileData;
    private java.time.LocalDateTime uploadedAt;

    public SessionMaterial() {
    }

    public SessionMaterial(long id, long sessionId, long uploadedBy, String fileName, String mimeType, byte[] fileData,
                           java.time.LocalDateTime uploadedAt) {
        this.id = id;
        this.sessionId = sessionId;
        this.uploadedBy = uploadedBy;
        this.fileName = fileName;
        this.mimeType = mimeType;
        this.fileData = fileData;
        this.uploadedAt = uploadedAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getSessionId() {
        return sessionId;
    }

    public void setSessionId(long sessionId) {
        this.sessionId = sessionId;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    public long getUploadedBy() {
        return uploadedBy;
    }

    public void setUploadedBy(long uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    public byte[] getFileData() {
        return fileData;
    }

    public void setFileData(byte[] fileData) {
        this.fileData = fileData;
    }

    public java.time.LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(java.time.LocalDateTime uploadedAt) {
        this.uploadedAt = uploadedAt;
    }
}

