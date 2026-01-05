package com.group3.ems.view_models;

/**
 * @author group3
 */

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.IntegerProperty;

public class SessionViewModel {
    private long id;
    private String title;
    private String venue;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String timeRangeText;
    private String presenterNames;
    private int capacity;
    private int registered;
    private int available;
    private String eventName;
    private IntegerProperty audienceCount;

    public SessionViewModel() {
    }

    public SessionViewModel(long id, String title, String venue, LocalDateTime startTime, LocalDateTime endTime) {
        this.id = id;
        this.title = title;
        this.venue = venue;
        this.startTime = startTime;
        this.endTime = endTime;
        this.timeRangeText = (startTime != null && endTime != null)
                ? startTime.toLocalTime() + " - " + endTime.toLocalTime()
                : "";
    }

    public SessionViewModel(long id,
            String title,
            String dateTimeRangeText,
            String presenterNames,
            int capacity,
            int registered,
            int available) {
        this.id = id;
        this.title = title;
        this.timeRangeText = dateTimeRangeText;
        this.presenterNames = presenterNames;
        this.capacity = capacity;
        this.registered = registered;
        this.available = available;
    }

    public SessionViewModel(long id, String title, String venue, LocalDateTime startTime, LocalDateTime endTime,
            String eventName) {
        this.id = id;
        this.title = title;
        this.venue = venue;
        this.startTime = startTime;
        this.endTime = endTime;
        this.eventName = eventName;
        this.timeRangeText = formatTimeRange(startTime, endTime);
        this.audienceCount = new SimpleIntegerProperty(0);

    }

    private String formatTimeRange(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null)
            return "N/A";
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        return start.format(formatter) + " - " + end.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getVenue() {
        return venue;
    }

    public void setVenue(String venue) {
        this.venue = venue;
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

    public String getTimeRangeText() {
        return timeRangeText;
    }

    public void setTimeRangeText(String timeRangeText) {
        this.timeRangeText = timeRangeText;
    }

    public String getPresenterNames() {
        return presenterNames;
    }

    public void setPresenterNames(String presenterNames) {
        this.presenterNames = presenterNames;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public int getRegistered() {
        return registered;
    }

    public void setRegistered(int registered) {
        this.registered = registered;
    }

    public int getAvailable() {
        return available;
    }

    public void setAvailable(int available) {
        this.available = available;
    }

    public String getEventName() {
        return eventName;
    }

    public void setEventName(String eventName) {
        this.eventName = eventName;
    }

    public IntegerProperty audienceCountProperty() {
        return audienceCount;
    }

    public int getAudienceCount() {
        return audienceCount.get();
    }

    public void setAudienceCount(int count) {
        this.audienceCount.set(count);
    }

    @Override
    public String toString() {
        String t = title != null ? title : "";
        String v = venue != null ? venue : "";
        String tr = timeRangeText != null ? timeRangeText : "";
        return tr.isBlank() ? (t + (v.isBlank() ? "" : " @ " + v)) : (tr + " • " + t + (v.isBlank() ? "" : " @ " + v));
    }
}