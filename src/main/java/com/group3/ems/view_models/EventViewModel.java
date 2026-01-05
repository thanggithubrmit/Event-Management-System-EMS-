package com.group3.ems.view_models;

/**
 * @author group3
 */

import com.group3.ems.models.Event;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.LongProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class EventViewModel {
    private final LongProperty id = new SimpleLongProperty();
    private final StringProperty name = new SimpleStringProperty();
    private final StringProperty subtitle = new SimpleStringProperty();
    private final StringProperty eventType = new SimpleStringProperty();
    private final StringProperty dateRange = new SimpleStringProperty();
    private final StringProperty startDateText = new SimpleStringProperty();
    private final StringProperty endDateText = new SimpleStringProperty();
    private final StringProperty location = new SimpleStringProperty();
    private final IntegerProperty registeredCount = new SimpleIntegerProperty();
    private final IntegerProperty capacity = new SimpleIntegerProperty();
    private final StringProperty statusText = new SimpleStringProperty();
    private final DoubleProperty capacityRatio = new SimpleDoubleProperty();

    // Backward-compat fields
    private final StringProperty status = new SimpleStringProperty();
    private final StringProperty availabilityText = new SimpleStringProperty();

    public EventViewModel() {
    }

    public EventViewModel(long id,
                          String name,
                          String type,
                          String dateRange,
                          String location,
                          String status,
                          String availabilityText) {
        this.id.set(id);
        this.name.set(name);
        this.eventType.set(type);
        this.dateRange.set(dateRange);
        this.location.set(location);
        this.status.set(status);
        this.availabilityText.set(availabilityText);
        this.statusText.set(status);
    }

    public long getId() {
        return id.get();
    }

    public void setId(long id) {
        this.id.set(id);
    }

    public String getName() {
        return name.get();
    }

    public void setName(String name) {
        this.name.set(name);
    }

    public StringProperty nameProperty() {
        return name;
    }

    public String getType() {
        return eventType.get();
    }

    public void setType(String type) {
        this.eventType.set(type);
    }

    public String getDateRange() {
        return dateRange.get();
    }

    public void setDateRange(String dateRange) {
        this.dateRange.set(dateRange);
    }

    public String getLocation() {
        return location.get();
    }

    public void setLocation(String location) {
        this.location.set(location);
    }

    public StringProperty locationProperty() {
        return location;
    }

    public String getStatus() {
        return status.get();
    }

    public void setStatus(String status) {
        this.status.set(status);
        this.statusText.set(status);
    }

    public String getAvailabilityText() {
        return availabilityText.get();
    }

    public void setAvailabilityText(String availabilityText) {
        this.availabilityText.set(availabilityText);
    }

    public static EventViewModel fromEvent(Event event) {
        EventViewModel vm = new EventViewModel();
        if (event == null) {
            return vm;
        }
        vm.id.set(event.getId());
        vm.name.set(event.getName());
        vm.subtitle.set(event.getDescription() != null ? event.getDescription() : "");
        vm.eventType.set(event.getType() != null ? event.getType().name() : "");
        String dateRange = (event.getStartDate() != null && event.getEndDate() != null)
                ? event.getStartDate() + " - " + event.getEndDate()
                : "";
        vm.dateRange.set(dateRange);
        vm.startDateText.set(event.getStartDate() != null ? event.getStartDate().toString() : "");
        vm.endDateText.set(event.getEndDate() != null ? event.getEndDate().toString() : "");
        vm.location.set(event.getLocation() != null ? event.getLocation() : "");
        int cap = event.getCapacity() != null ? event.getCapacity() : 0;
        vm.capacity.set(cap);
        vm.registeredCount.set(0);
        vm.capacityRatio.set(cap > 0 ? 0.0 : 0.0);
        vm.statusText.set(event.getStatus() != null ? event.getStatus().name() : "");
        vm.status.set(vm.statusText.get());
        vm.availabilityText.set("View");
        return vm;
    }

    public String getStartDateText() {
        return startDateText.get();
    }

    public StringProperty startDateTextProperty() {
        return startDateText;
    }

    public String getEndDateText() {
        return endDateText.get();
    }

    public StringProperty endDateTextProperty() {
        return endDateText;
    }

    public String getSubtitle() {
        return subtitle.get();
    }

    public StringProperty subtitleProperty() {
        return subtitle;
    }

    public String getEventType() {
        return eventType.get();
    }

    public StringProperty eventTypeProperty() {
        return eventType;
    }

    public int getRegisteredCount() {
        return registeredCount.get();
    }

    public IntegerProperty registeredCountProperty() {
        return registeredCount;
    }

    public int getCapacity() {
        return capacity.get();
    }

    public IntegerProperty capacityProperty() {
        return capacity;
    }

    public String getStatusText() {
        return statusText.get();
    }

    public StringProperty statusTextProperty() {
        return statusText;
    }

    public double getCapacityRatio() {
        return capacityRatio.get();
    }

    public DoubleProperty capacityRatioProperty() {
        return capacityRatio;
    }

    @Override
    public String toString() {
        String n = getName();
        return n != null ? n : "";
    }
}

