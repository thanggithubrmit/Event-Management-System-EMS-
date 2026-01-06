package com.group3.ems.view_controllers.dialogs;

/**
 * @author group3
 */

import com.group3.ems.controllers.EventAdminController;
import com.group3.ems.models.Person;
import com.group3.ems.models.Session;
import com.group3.ems.models.enums.SessionStatus;
import com.group3.ems.view_models.SessionViewModel;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.GridPane;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class SessionEditDialog extends Dialog<Session> {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final TextField title = new TextField();
    private final TextArea description = new TextArea();
    private final TextField venue = new TextField();
    private final DatePicker startDate = new DatePicker();
    private final TextField startTime = new TextField();
    private final DatePicker endDate = new DatePicker();
    private final TextField endTime = new TextField();
    private final TextField capacity = new TextField();
    private final TextField basePrice = new TextField();
    private final ComboBox<SessionStatus> status = new ComboBox<>(FXCollections.observableArrayList(SessionStatus.values()));
    private final ObservableList<Person> assignedPresenters = FXCollections.observableArrayList();
    private final ListView<Person> presentersListView = new ListView<>(assignedPresenters);
    private final EventAdminController controller;
    private final Long sessionId;

    public SessionEditDialog(Session existing, SessionViewModel existingVm, EventAdminController controller) {
        this.controller = controller;
        Long sid = null;
        if (existing != null && existing.getId() > 0) {
            sid = existing.getId();
        } else if (existingVm != null && existingVm.getId() > 0) {
            sid = existingVm.getId();
        }
        this.sessionId = sid;
        setTitle((existing == null && existingVm == null) ? "Create Session" : "Edit Session");
        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Title"), title);
        grid.addRow(1, new Label("Description"), description);
        grid.addRow(2, new Label("Venue"), venue);
        grid.addRow(3, new Label("Start date"), startDate);
        grid.addRow(4, new Label("Start time (HH:mm)"), startTime);
        grid.addRow(5, new Label("End date"), endDate);
        grid.addRow(6, new Label("End time (HH:mm)"), endTime);
        grid.addRow(7, new Label("Capacity"), capacity);
        grid.addRow(8, new Label("Base price (STANDARD)"), basePrice);
        grid.addRow(9, new Label("Status"), status);

        VBox contentBox = new VBox(10);
        contentBox.getChildren().add(grid);
        contentBox.getChildren().add(new Label("Base price for STANDARD tickets. Other ticket types may apply discounts or surcharges."));

        if (sessionId != null && controller != null) {
            Label presentersLabel = new Label("Assigned Presenters:");
            presentersListView.setPrefHeight(120);
            presentersListView.setCellFactory(list -> new ListCell<>() {
                @Override
                protected void updateItem(Person person, boolean empty) {
                    super.updateItem(person, empty);
                    if (empty || person == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        HBox hbox = new HBox(10);
                        Label nameLabel = new Label(person.getFullName());
                        nameLabel.setPrefWidth(200);
                        Button removeBtn = new Button("Remove");
                        removeBtn.setOnAction(e -> {
                            if (sessionId != null && controller != null) {
                                controller.removePresenterFromSession(sessionId, person.getId());
                                assignedPresenters.remove(person);
                            }
                        });
                        hbox.getChildren().addAll(nameLabel, removeBtn);
                        setGraphic(hbox);
                    }
                }
            });
            contentBox.getChildren().add(presentersLabel);
            contentBox.getChildren().add(presentersListView);
        }

        getDialogPane().setContent(contentBox);

        description.setPrefRowCount(3);
        description.setWrapText(true);

        startTime.setPromptText("09:00");
        endTime.setPromptText("10:30");
        basePrice.setPromptText("0.00");

        if (existing != null) {
            title.setText(existing.getTitle());
            venue.setText(existing.getVenue());
            description.setText(existing.getDescription());
            if (existing.getStartTime() != null) {
                startDate.setValue(existing.getStartTime().toLocalDate());
                startTime.setText(TIME.format(existing.getStartTime().toLocalTime()));
            }
            if (existing.getEndTime() != null) {
                endDate.setValue(existing.getEndTime().toLocalDate());
                endTime.setText(TIME.format(existing.getEndTime().toLocalTime()));
            }
            capacity.setText(String.valueOf(existing.getCapacity()));
            basePrice.setText(existing.getBasePrice() != null
                    ? existing.getBasePrice().setScale(2, RoundingMode.HALF_UP).toPlainString()
                    : "0.00");
            status.getSelectionModel().select(existing.getStatus() != null ? existing.getStatus() : SessionStatus.SCHEDULED);
        } else if (existingVm != null) {
            title.setText(existingVm.getTitle());
            venue.setText(existingVm.getVenue());
            capacity.setText(String.valueOf(existingVm.getCapacity()));
            status.getSelectionModel().select(SessionStatus.SCHEDULED);
            if (existingVm.getStartTime() != null) {
                startDate.setValue(existingVm.getStartTime().toLocalDate());
                startTime.setText(TIME.format(existingVm.getStartTime().toLocalTime()));
            }
            if (existingVm.getEndTime() != null) {
                endDate.setValue(existingVm.getEndTime().toLocalDate());
                endTime.setText(TIME.format(existingVm.getEndTime().toLocalTime()));
            }
            basePrice.setText("0.00");
        } else {
            status.getSelectionModel().select(SessionStatus.SCHEDULED);
            basePrice.setText("0.00");
        }

        if (sessionId != null && controller != null) {
            loadAssignedPresenters();
        }

        Button okBtn = (Button) getDialogPane().lookupButton(ButtonType.OK);
        okBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
            String t = title.getText() != null ? title.getText().trim() : "";
            if (t.isBlank()) {
                new Alert(Alert.AlertType.WARNING, "Title is required.").showAndWait();
                evt.consume();
                return;
            }
            if (startDate.getValue() == null || endDate.getValue() == null) {
                new Alert(Alert.AlertType.WARNING, "Start date and end date are required.").showAndWait();
                evt.consume();
                return;
            }
            LocalTime stTime;
            LocalTime enTime;
            try {
                stTime = LocalTime.parse(startTime.getText().trim(), TIME);
                enTime = LocalTime.parse(endTime.getText().trim(), TIME);
            } catch (Exception ex) {
                new Alert(Alert.AlertType.WARNING, "Start/End time must be in HH:mm (e.g., 09:30).").showAndWait();
                evt.consume();
                return;
            }
            LocalDateTime st = LocalDateTime.of(startDate.getValue(), stTime);
            LocalDateTime en = LocalDateTime.of(endDate.getValue(), enTime);
            if (!en.isAfter(st)) {
                new Alert(Alert.AlertType.WARNING, "End date/time must be after start date/time.").showAndWait();
                evt.consume();
                return;
            }
            try {
                int cap = Integer.parseInt(capacity.getText().trim());
                if (cap <= 0) throw new NumberFormatException();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.WARNING, "Capacity must be a positive number.").showAndWait();
                evt.consume();
                return;
            }

            // Base price validation (>= 0, empty => 0)
            String bpText = basePrice.getText() != null ? basePrice.getText().trim() : "";
            if (!bpText.isBlank()) {
                try {
                    BigDecimal bp = new BigDecimal(bpText).setScale(2, RoundingMode.HALF_UP);
                    if (bp.compareTo(BigDecimal.ZERO) < 0) throw new NumberFormatException();
                } catch (Exception ex) {
                    new Alert(Alert.AlertType.WARNING, "Base price must be a non-negative number (e.g., 0 or 25.00).").showAndWait();
                    evt.consume();
                }
            }
        });

        setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            Session s = new Session();
            s.setTitle(title.getText() != null ? title.getText().trim() : null);
            s.setDescription(description.getText() != null ? description.getText().trim() : null);
            s.setVenue(venue.getText() != null ? venue.getText().trim() : null);
            LocalTime stTime = LocalTime.parse(startTime.getText().trim(), TIME);
            LocalTime enTime = LocalTime.parse(endTime.getText().trim(), TIME);
            s.setStartTime(LocalDateTime.of(startDate.getValue(), stTime));
            s.setEndTime(LocalDateTime.of(endDate.getValue(), enTime));
            s.setCapacity(Integer.parseInt(capacity.getText().trim()));
            String bpText = basePrice.getText() != null ? basePrice.getText().trim() : "";
            BigDecimal bp = BigDecimal.ZERO;
            if (!bpText.isBlank()) {
                bp = new BigDecimal(bpText);
            }
            if (bp.compareTo(BigDecimal.ZERO) < 0) {
                bp = BigDecimal.ZERO;
            }
            s.setBasePrice(bp.setScale(2, RoundingMode.HALF_UP));
            s.setStatus(status.getSelectionModel().getSelectedItem() != null ? status.getSelectionModel().getSelectedItem() : SessionStatus.SCHEDULED);
            return s;
        });
    }

    private void loadAssignedPresenters() {
        if (sessionId == null || controller == null) return;
        try {
            assignedPresenters.clear();
            assignedPresenters.addAll(controller.findPresentersForSession(sessionId));
        } catch (Exception e) {
            // Silently handle errors, presenter list will remain empty
        }
    }
}


