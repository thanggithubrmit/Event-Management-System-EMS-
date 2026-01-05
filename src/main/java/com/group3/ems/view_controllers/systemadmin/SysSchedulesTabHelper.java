package com.group3.ems.view_controllers.systemadmin;

/**
 * @author group3
 */

import com.group3.ems.controllers.SystemAdminController;
import com.group3.ems.models.Schedule;
import com.group3.ems.utils.LocalStorageUtil;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class SysSchedulesTabHelper {

    private static final Logger LOGGER = LoggerFactory.getLogger(SysSchedulesTabHelper.class);

    private final SystemAdminController controller;
    private boolean isLoaded = false;
    private final TableView<Schedule> schedulesTableView;
    private final TableColumn<Schedule, Long> scheduleIdCol;
    private final TableColumn<Schedule, Long> scheduleAttendeeIdCol;
    private final TableColumn<Schedule, Long> scheduleSessionIdCol;
    private final TableColumn<Schedule, String> scheduleCreatedAtCol;
    private final TextField searchField;
    private final Button searchButton;
    private final Button clearFiltersButton;
    private final Button refreshButton;
    private final Button createButton;
    private final Button editButton;
    private final Button deleteButton;

    public SysSchedulesTabHelper(SystemAdminController controller,
                                 TableView<Schedule> schedulesTableView,
                                 TableColumn<Schedule, Long> scheduleIdCol,
                                 TableColumn<Schedule, Long> scheduleAttendeeIdCol,
                                 TableColumn<Schedule, Long> scheduleSessionIdCol,
                                 TableColumn<Schedule, String> scheduleCreatedAtCol,
                                 TextField searchField,
                                 Button searchButton,
                                 Button clearFiltersButton,
                                 Button refreshButton,
                                 Button createButton,
                                 Button editButton,
                                 Button deleteButton) {
        this.controller = Objects.requireNonNull(controller);
        this.schedulesTableView = schedulesTableView;
        this.scheduleIdCol = scheduleIdCol;
        this.scheduleAttendeeIdCol = scheduleAttendeeIdCol;
        this.scheduleSessionIdCol = scheduleSessionIdCol;
        this.scheduleCreatedAtCol = scheduleCreatedAtCol;
        this.searchField = searchField;
        this.searchButton = searchButton;
        this.clearFiltersButton = clearFiltersButton;
        this.refreshButton = refreshButton;
        this.createButton = createButton;
        this.editButton = editButton;
        this.deleteButton = deleteButton;
    }

    public void init() {
        setupTable();
        setupButtons();
        // Don't refresh here - will be called async when tab is selected
    }

    public boolean isLoaded() {
        return isLoaded;
    }

    private void setupTable() {
        if (scheduleIdCol != null) {
            scheduleIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
            scheduleIdCol.setSortable(true);
        }
        if (scheduleAttendeeIdCol != null) {
            scheduleAttendeeIdCol.setCellValueFactory(new PropertyValueFactory<>("attendeeId"));
            scheduleAttendeeIdCol.setSortable(true);
        }
        if (scheduleSessionIdCol != null) {
            scheduleSessionIdCol.setCellValueFactory(new PropertyValueFactory<>("sessionId"));
            scheduleSessionIdCol.setSortable(true);
        }
        if (scheduleCreatedAtCol != null) {
            scheduleCreatedAtCol.setCellValueFactory(c -> {
                LocalDateTime createdAt = c.getValue().getCreatedAt();
                return new javafx.beans.property.SimpleStringProperty(
                        createdAt != null ? createdAt.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) : "");
            });
            scheduleCreatedAtCol.setSortable(true);
        }
        if (schedulesTableView != null) {
            schedulesTableView.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        }
    }

    private void setupButtons() {
        if (searchButton != null) {
            searchButton.setOnAction(e -> applyFilters());
        }
        if (clearFiltersButton != null) {
            clearFiltersButton.setOnAction(e -> clearFilters());
        }
        if (refreshButton != null) {
            refreshButton.setOnAction(e -> refresh());
        }
        if (createButton != null) {
            createButton.setOnAction(e -> onCreateClicked());
        }
        if (editButton != null) {
            editButton.setOnAction(e -> onEditClicked());
        }
        if (deleteButton != null) {
            deleteButton.setOnAction(e -> onDeleteClicked());
        }
    }

    public void refreshAsync() {
        if (controller == null || schedulesTableView == null) return;

        Task<List<Schedule>> task = new Task<List<Schedule>>() {
            @Override
            protected List<Schedule> call() throws Exception {
                return controller.findAllSchedules();
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    schedulesTableView.setItems(FXCollections.observableArrayList(getValue()));
                    isLoaded = true;
                });
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to refresh schedules", getException());
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR, 
                        "Failed to load schedules: " + getException().getMessage()).showAndWait();
                });
            }
        };

        new Thread(task).start();
    }

    public void refresh() {
        refreshAsync();
    }

    public void applyFilters() {
        if (controller == null || schedulesTableView == null) return;
        String searchText = searchField != null ? searchField.getText() : null;

        Task<List<Schedule>> task = new Task<List<Schedule>>() {
            @Override
            protected List<Schedule> call() throws Exception {
                return controller.filterSchedules(searchText);
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    schedulesTableView.setItems(FXCollections.observableArrayList(getValue()));
                });
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to filter schedules", getException());
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR, 
                        "Failed to filter schedules: " + getException().getMessage()).showAndWait();
                });
            }
        };

        new Thread(task).start();
    }

    public void clearFilters() {
        if (searchField != null) searchField.clear();
        refreshAsync();
    }

    private long getCurrentAdminId() {
        return LocalStorageUtil.loadCurrentUser()
                .map(u -> u.personId())
                .orElseThrow(() -> new IllegalStateException("No logged-in user"));
    }

    private void onCreateClicked() {
        Dialog<Schedule> dialog = new Dialog<>();
        dialog.setTitle("Create Schedule");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField attendeeIdField = new TextField();
        TextField sessionIdField = new TextField();

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Attendee ID:"), attendeeIdField);
        grid.addRow(1, new Label("Session ID:"), sessionIdField);
        dialog.getDialogPane().setContent(grid);

        Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            if (attendeeIdField.getText().trim().isBlank() || sessionIdField.getText().trim().isBlank()) {
                new Alert(Alert.AlertType.WARNING, "Attendee ID and Session ID are required").showAndWait();
                e.consume();
                return;
            }
            try {
                Long.parseLong(attendeeIdField.getText().trim());
                Long.parseLong(sessionIdField.getText().trim());
            } catch (NumberFormatException ex) {
                new Alert(Alert.AlertType.WARNING, "IDs must be numbers").showAndWait();
                e.consume();
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            try {
                Schedule schedule = new Schedule();
                schedule.setAttendeeId(Long.parseLong(attendeeIdField.getText().trim()));
                schedule.setSessionId(Long.parseLong(sessionIdField.getText().trim()));
                schedule.setCreatedAt(LocalDateTime.now());
                controller.createSchedule(schedule, getCurrentAdminId());
                refresh();
                new Alert(Alert.AlertType.INFORMATION, "Schedule created successfully").showAndWait();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Error creating schedule: " + ex.getMessage()).showAndWait();
            }
            return null;
        });

        dialog.showAndWait();
    }

    private void onEditClicked() {
        Schedule selected = schedulesTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a schedule to edit").showAndWait();
            return;
        }

        Dialog<Schedule> dialog = new Dialog<>();
        dialog.setTitle("Edit Schedule");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField attendeeIdField = new TextField(String.valueOf(selected.getAttendeeId()));
        TextField sessionIdField = new TextField(String.valueOf(selected.getSessionId()));

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Schedule ID:"), new Label(String.valueOf(selected.getId())));
        grid.addRow(1, new Label("Attendee ID:"), attendeeIdField);
        grid.addRow(2, new Label("Session ID:"), sessionIdField);
        dialog.getDialogPane().setContent(grid);

        Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            if (attendeeIdField.getText().trim().isBlank() || sessionIdField.getText().trim().isBlank()) {
                new Alert(Alert.AlertType.WARNING, "Attendee ID and Session ID are required").showAndWait();
                e.consume();
                return;
            }
            try {
                Long.parseLong(attendeeIdField.getText().trim());
                Long.parseLong(sessionIdField.getText().trim());
            } catch (NumberFormatException ex) {
                new Alert(Alert.AlertType.WARNING, "IDs must be numbers").showAndWait();
                e.consume();
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            try {
                selected.setAttendeeId(Long.parseLong(attendeeIdField.getText().trim()));
                selected.setSessionId(Long.parseLong(sessionIdField.getText().trim()));
                controller.updateSchedule(selected, getCurrentAdminId());
                refresh();
                new Alert(Alert.AlertType.INFORMATION, "Schedule updated successfully").showAndWait();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Error updating schedule: " + ex.getMessage()).showAndWait();
            }
            return null;
        });

        dialog.showAndWait();
    }

    private void onDeleteClicked() {
        Schedule selected = schedulesTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a schedule to delete").showAndWait();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText("Delete Schedule");
        confirm.setContentText("Are you sure you want to delete schedule ID " + selected.getId() + "?\n" +
                "This action cannot be undone and may affect related records.");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                controller.deleteSchedule(selected.getId(), getCurrentAdminId());
                refresh();
                new Alert(Alert.AlertType.INFORMATION, "Schedule deleted successfully").showAndWait();
            } catch (Exception ex) {
                String msg = ex.getMessage();
                if (msg != null && (msg.toLowerCase().contains("foreign key") || msg.toLowerCase().contains("constraint"))) {
                    new Alert(Alert.AlertType.ERROR, "Cannot delete schedule: related records exist.").showAndWait();
                } else {
                    new Alert(Alert.AlertType.ERROR, "Error deleting schedule: " + msg).showAndWait();
                }
            }
        }
    }
}

