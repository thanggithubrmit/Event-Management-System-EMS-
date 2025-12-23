package com.groupX.ems.view_controllers.dialogs;

/**
 * @author 13
 */

import com.groupX.ems.models.Event;
import com.groupX.ems.models.enums.EventStatus;
import com.groupX.ems.models.enums.EventType;
import com.groupX.ems.view_models.EventViewModel;
import javafx.collections.FXCollections;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

public class EventEditDialog extends Dialog<Event> {
    private final TextField name = new TextField();
    private final TextArea description = new TextArea();
    private final ComboBox<EventType> type = new ComboBox<>(FXCollections.observableArrayList(EventType.values()));
    private final DatePicker start = new DatePicker();
    private final DatePicker end = new DatePicker();
    private final ComboBox<EventStatus> status = new ComboBox<>(FXCollections.observableArrayList(EventStatus.values()));
    private final TextField location = new TextField();
    private final TextField capacity = new TextField();

    public EventEditDialog(EventViewModel existing) {
        setTitle(existing == null ? "Create Event" : "Edit Event");
        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Name"), name);
        grid.addRow(1, new Label("Description"), description);
        grid.addRow(2, new Label("Type"), type);
        grid.addRow(3, new Label("Start"), start);
        grid.addRow(4, new Label("End"), end);
        grid.addRow(5, new Label("Status"), status);
        grid.addRow(6, new Label("Location"), location);
        grid.addRow(7, new Label("Capacity"), capacity);
        getDialogPane().setContent(grid);

        if (existing != null) {
            name.setText(existing.getName());
            location.setText(existing.getLocation());
            description.setText(existing.getSubtitle());
            capacity.setText(String.valueOf(existing.getCapacity()));
            try {
                if (existing.getEventType() != null && !existing.getEventType().isBlank()) {
                    type.getSelectionModel().select(EventType.valueOf(existing.getEventType().trim().toUpperCase()));
                }
            } catch (Exception ignored) {
            }
            try {
                if (existing.getStatusText() != null && !existing.getStatusText().isBlank()) {
                    status.getSelectionModel().select(EventStatus.valueOf(existing.getStatusText().trim().toUpperCase()));
                }
            } catch (Exception ignored) {
            }
            try {
                if (existing.getStartDateText() != null && !existing.getStartDateText().isBlank()) {
                    start.setValue(java.time.LocalDate.parse(existing.getStartDateText().trim()));
                }
            } catch (Exception ignored) {
            }
            try {
                if (existing.getEndDateText() != null && !existing.getEndDateText().isBlank()) {
                    end.setValue(java.time.LocalDate.parse(existing.getEndDateText().trim()));
                }
            } catch (Exception ignored) {
            }
        }
        if (type.getSelectionModel().getSelectedItem() == null) type.getSelectionModel().selectFirst();
        if (status.getSelectionModel().getSelectedItem() == null) status.getSelectionModel().select(EventStatus.SCHEDULED);

        description.setPrefRowCount(3);
        description.setWrapText(true);

        Button okBtn = (Button) getDialogPane().lookupButton(ButtonType.OK);
        okBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
            String n = name.getText() != null ? name.getText().trim() : "";
            if (n.isBlank()) {
                new Alert(Alert.AlertType.WARNING, "Name is required.").showAndWait();
                evt.consume();
                return;
            }
            if (start.getValue() == null || end.getValue() == null) {
                new Alert(Alert.AlertType.WARNING, "Start and end dates are required.").showAndWait();
                evt.consume();
                return;
            }
            if (end.getValue().isBefore(start.getValue())) {
                new Alert(Alert.AlertType.WARNING, "End date cannot be before start date.").showAndWait();
                evt.consume();
                return;
            }
            String capText = capacity.getText() != null ? capacity.getText().trim() : "";
            if (!capText.isBlank()) {
                try {
                    int c = Integer.parseInt(capText);
                    if (c < 0) throw new NumberFormatException();
                } catch (Exception ex) {
                    new Alert(Alert.AlertType.WARNING, "Capacity must be a non-negative number.").showAndWait();
                    evt.consume();
                }
            }
        });

        setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            Event e = new Event();
            e.setName(name.getText() != null ? name.getText().trim() : null);
            e.setType(type.getSelectionModel().getSelectedItem());
            e.setStartDate(start.getValue());
            e.setEndDate(end.getValue());
            e.setStatus(status.getSelectionModel().getSelectedItem());
            e.setLocation(location.getText() != null ? location.getText().trim() : null);
            e.setDescription(description.getText() != null ? description.getText().trim() : null);
            String capText = capacity.getText() != null ? capacity.getText().trim() : "";
            e.setCapacity(capText.isBlank() ? 0 : Integer.parseInt(capText));
            return e;
        });
    }
}


