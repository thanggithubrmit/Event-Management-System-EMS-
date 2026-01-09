package com.group3.ems.view_controllers.systemadmin;

/**
 * @author group3
 */

import com.group3.ems.controllers.SystemAdminController;
import com.group3.ems.models.Event;
import com.group3.ems.models.enums.EventStatus;
import com.group3.ems.models.enums.EventType;
import com.group3.ems.utils.LocalStorageUtil;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class SysEventsTabHelper {

    private static final Logger LOGGER = LoggerFactory.getLogger(SysEventsTabHelper.class);

    private final SystemAdminController controller;
    private boolean isLoaded = false;
    private final TableView<Event> eventsTableView;
    private final TableColumn<Event, Long> eventIdCol;
    private final TableColumn<Event, String> eventNameCol;
    private final TableColumn<Event, String> eventTypeCol;
    private final TableColumn<Event, String> eventStatusCol;
    private final TableColumn<Event, String> eventStartCol;
    private final TableColumn<Event, String> eventLocationCol;
    private final TextField searchField;
    private final ComboBox<EventStatus> statusFilterComboBox;
    private final ComboBox<EventType> typeFilterComboBox;
    private final Button searchButton;
    private final Button clearFiltersButton;
    private final Button refreshButton;
    private final Button createButton;
    private final Button editButton;
    private final Button deleteButton;
    private final Button uploadImageButton;

    public SysEventsTabHelper(SystemAdminController controller,
                              TableView<Event> eventsTableView,
                              TableColumn<Event, Long> eventIdCol,
                              TableColumn<Event, String> eventNameCol,
                              TableColumn<Event, String> eventTypeCol,
                              TableColumn<Event, String> eventStatusCol,
                              TableColumn<Event, String> eventStartCol,
                              TableColumn<Event, String> eventLocationCol,
                              TextField searchField,
                              ComboBox<EventStatus> statusFilterComboBox,
                              ComboBox<EventType> typeFilterComboBox,
                              Button searchButton,
                              Button clearFiltersButton,
                              Button refreshButton,
                              Button createButton,
                              Button editButton,
                              Button deleteButton,
                              Button uploadImageButton) {
        this.controller = Objects.requireNonNull(controller);
        this.eventsTableView = eventsTableView;
        this.eventIdCol = eventIdCol;
        this.eventNameCol = eventNameCol;
        this.eventTypeCol = eventTypeCol;
        this.eventStatusCol = eventStatusCol;
        this.eventStartCol = eventStartCol;
        this.eventLocationCol = eventLocationCol;
        this.searchField = searchField;
        this.statusFilterComboBox = statusFilterComboBox;
        this.typeFilterComboBox = typeFilterComboBox;
        this.searchButton = searchButton;
        this.clearFiltersButton = clearFiltersButton;
        this.refreshButton = refreshButton;
        this.createButton = createButton;
        this.editButton = editButton;
        this.deleteButton = deleteButton;
        this.uploadImageButton = uploadImageButton;
    }

    public void init() {
        setupTable();
        setupFilters();
        setupButtons();
    }

    public boolean isLoaded() {
        return isLoaded;
    }

    private void setupTable() {
        if (eventIdCol != null) {
            eventIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
            eventIdCol.setSortable(true);
        }
        if (eventNameCol != null) {
            eventNameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
            eventNameCol.setSortable(true);
        }
        if (eventTypeCol != null) {
            eventTypeCol.setCellValueFactory(c -> {
                return new javafx.beans.property.SimpleStringProperty(
                        c.getValue().getType() != null ? c.getValue().getType().name() : "");
            });
            eventTypeCol.setSortable(true);
        }
        if (eventStatusCol != null) {
            eventStatusCol.setCellValueFactory(c -> {
                return new javafx.beans.property.SimpleStringProperty(
                        c.getValue().getStatus() != null ? c.getValue().getStatus().name() : "");
            });
            eventStatusCol.setSortable(true);
        }
        if (eventStartCol != null) {
            eventStartCol.setCellValueFactory(c -> {
                return new javafx.beans.property.SimpleStringProperty(
                        c.getValue().getStartDate() != null ? c.getValue().getStartDate().toString() : "");
            });
            eventStartCol.setSortable(true);
        }
        if (eventLocationCol != null) {
            eventLocationCol.setCellValueFactory(new PropertyValueFactory<>("location"));
            eventLocationCol.setSortable(true);
        }
        if (eventsTableView != null) {
            eventsTableView.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
            eventStartCol.getSortType();
            eventsTableView.getSortOrder().add(eventStartCol);
            eventStartCol.setSortType(TableColumn.SortType.DESCENDING);
        }
    }

    private void setupFilters() {
        if (statusFilterComboBox != null) {
            statusFilterComboBox.getItems().addAll(EventStatus.values());
            statusFilterComboBox.setPromptText("All Statuses");
        }
        if (typeFilterComboBox != null) {
            typeFilterComboBox.getItems().addAll(EventType.values());
            typeFilterComboBox.setPromptText("All Types");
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
        if (uploadImageButton != null) {
            uploadImageButton.setOnAction(e -> onUploadImageClicked());
        }
    }

    private void onUploadImageClicked() {
        if (controller == null || eventsTableView == null) return;
        Event selected = eventsTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.INFORMATION, "Select an event first.").showAndWait();
            return;
        }

        Window window = eventsTableView.getScene() != null ? eventsTableView.getScene().getWindow() : null;
        FileChooser fc = new FileChooser();
        fc.setTitle("Select Event Image");
        fc.getExtensionFilters().setAll(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.webp")
        );
        java.io.File file = fc.showOpenDialog(window);
        if (file == null) return;

        Dialog<ImageMeta> metaDialog = new Dialog<>();
        metaDialog.setTitle("Image Details");
        metaDialog.setHeaderText("Upload image for Event ID " + selected.getId());
        metaDialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField descField = new TextField();
        descField.setPromptText("Description (optional)");
        CheckBox primaryCb = new CheckBox("Set as primary image");
        primaryCb.setSelected(true);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Description:"), descField);
        grid.add(primaryCb, 1, 1);
        metaDialog.getDialogPane().setContent(grid);

        metaDialog.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            return new ImageMeta(descField.getText(), primaryCb.isSelected());
        });

        Optional<ImageMeta> metaOpt = metaDialog.showAndWait();
        if (metaOpt.isEmpty()) return;
        ImageMeta meta = metaOpt.get();

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                byte[] bytes = Files.readAllBytes(file.toPath());
                controller.uploadEventImage(selected.getId(), bytes, meta.description(), meta.setPrimary(), getCurrentAdminId());
                return null;
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> new Alert(Alert.AlertType.INFORMATION, "Image uploaded successfully.").showAndWait());
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to upload event image", getException());
                Platform.runLater(() -> new Alert(Alert.AlertType.ERROR, "Image upload failed: " + getException().getMessage()).showAndWait());
            }
        };
        new Thread(task).start();
    }

    private record ImageMeta(String description, boolean setPrimary) {
    }

    public void refreshAsync() {
        if (controller == null || eventsTableView == null) return;

        Task<List<Event>> task = new Task<List<Event>>() {
            @Override
            protected List<Event> call() throws Exception {
                return controller.findAllEvents();
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    eventsTableView.setItems(FXCollections.observableArrayList(getValue()));
                    isLoaded = true;
                });
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to refresh events", getException());
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR, 
                        "Failed to load events: " + getException().getMessage()).showAndWait();
                });
            }
        };

        new Thread(task).start();
    }

    public void refresh() {
        refreshAsync();
    }

    public void applyFilters() {
        if (controller == null || eventsTableView == null) return;
        String searchText = searchField != null ? searchField.getText() : null;
        EventStatus status = statusFilterComboBox != null ? statusFilterComboBox.getValue() : null;
        EventType type = typeFilterComboBox != null ? typeFilterComboBox.getValue() : null;

        Task<List<Event>> task = new Task<List<Event>>() {
            @Override
            protected List<Event> call() throws Exception {
                return controller.filterEvents(searchText, status, type);
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    eventsTableView.setItems(FXCollections.observableArrayList(getValue()));
                });
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to filter events", getException());
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR, 
                        "Failed to filter events: " + getException().getMessage()).showAndWait();
                });
            }
        };

        new Thread(task).start();
    }

    public void clearFilters() {
        if (searchField != null) searchField.clear();
        if (statusFilterComboBox != null) statusFilterComboBox.getSelectionModel().clearSelection();
        if (typeFilterComboBox != null) typeFilterComboBox.getSelectionModel().clearSelection();
        refreshAsync();
    }

    private long getCurrentAdminId() {
        return LocalStorageUtil.loadCurrentUser()
                .map(u -> u.personId())
                .orElseThrow(() -> new IllegalStateException("No logged-in user"));
    }

    private void onCreateClicked() {
        Dialog<Event> dialog = new Dialog<>();
        dialog.setTitle("Create Event");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField nameField = new TextField();
        TextArea descriptionField = new TextArea();
        descriptionField.setPrefRowCount(3);
        ComboBox<EventType> typeComboBox = new ComboBox<>(FXCollections.observableArrayList(EventType.values()));
        DatePicker startDatePicker = new DatePicker();
        DatePicker endDatePicker = new DatePicker();
        ComboBox<EventStatus> statusComboBox = new ComboBox<>(FXCollections.observableArrayList(EventStatus.values()));
        TextField locationField = new TextField();
        TextField capacityField = new TextField();

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Name:"), nameField);
        grid.addRow(1, new Label("Description:"), descriptionField);
        grid.addRow(2, new Label("Type:"), typeComboBox);
        grid.addRow(3, new Label("Start Date:"), startDatePicker);
        grid.addRow(4, new Label("End Date:"), endDatePicker);
        grid.addRow(5, new Label("Status:"), statusComboBox);
        grid.addRow(6, new Label("Location:"), locationField);
        grid.addRow(7, new Label("Capacity:"), capacityField);
        dialog.getDialogPane().setContent(grid);

        typeComboBox.getSelectionModel().selectFirst();
        statusComboBox.getSelectionModel().select(EventStatus.SCHEDULED);

        Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            if (nameField.getText().trim().isBlank()) {
                new Alert(Alert.AlertType.WARNING, "Name is required").showAndWait();
                e.consume();
                return;
            }
            if (startDatePicker.getValue() == null || endDatePicker.getValue() == null) {
                new Alert(Alert.AlertType.WARNING, "Start and end dates are required").showAndWait();
                e.consume();
                return;
            }
            if (endDatePicker.getValue().isBefore(startDatePicker.getValue())) {
                new Alert(Alert.AlertType.WARNING, "End date cannot be before start date").showAndWait();
                e.consume();
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            try {
                Event event = new Event();
                event.setName(nameField.getText().trim());
                event.setDescription(descriptionField.getText().trim());
                event.setType(typeComboBox.getValue());
                event.setStartDate(startDatePicker.getValue());
                event.setEndDate(endDatePicker.getValue());
                event.setStatus(statusComboBox.getValue());
                event.setLocation(locationField.getText().trim());
                if (!capacityField.getText().trim().isBlank()) {
                    try {
                        event.setCapacity(Integer.parseInt(capacityField.getText().trim()));
                    } catch (NumberFormatException ignored) {}
                }
                controller.createEvent(event, getCurrentAdminId());
                refresh();
                new Alert(Alert.AlertType.INFORMATION, "Event created successfully").showAndWait();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Error creating event: " + ex.getMessage()).showAndWait();
            }
            return null;
        });

        dialog.showAndWait();
    }

    private void onEditClicked() {
        Event selected = eventsTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Please select an event to edit").showAndWait();
            return;
        }

        Dialog<Event> dialog = new Dialog<>();
        dialog.setTitle("Edit Event");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField nameField = new TextField(selected.getName());
        TextArea descriptionField = new TextArea(selected.getDescription());
        descriptionField.setPrefRowCount(3);
        ComboBox<EventType> typeComboBox = new ComboBox<>(FXCollections.observableArrayList(EventType.values()));
        typeComboBox.getSelectionModel().select(selected.getType());
        DatePicker startDatePicker = new DatePicker(selected.getStartDate());
        DatePicker endDatePicker = new DatePicker(selected.getEndDate());
        ComboBox<EventStatus> statusComboBox = new ComboBox<>(FXCollections.observableArrayList(EventStatus.values()));
        statusComboBox.getSelectionModel().select(selected.getStatus());
        TextField locationField = new TextField(selected.getLocation());
        TextField capacityField = new TextField(selected.getCapacity() != null ? String.valueOf(selected.getCapacity()) : "");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Name:"), nameField);
        grid.addRow(1, new Label("Description:"), descriptionField);
        grid.addRow(2, new Label("Type:"), typeComboBox);
        grid.addRow(3, new Label("Start Date:"), startDatePicker);
        grid.addRow(4, new Label("End Date:"), endDatePicker);
        grid.addRow(5, new Label("Status:"), statusComboBox);
        grid.addRow(6, new Label("Location:"), locationField);
        grid.addRow(7, new Label("Capacity:"), capacityField);
        dialog.getDialogPane().setContent(grid);

        Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            if (nameField.getText().trim().isBlank()) {
                new Alert(Alert.AlertType.WARNING, "Name is required").showAndWait();
                e.consume();
                return;
            }
            if (startDatePicker.getValue() == null || endDatePicker.getValue() == null) {
                new Alert(Alert.AlertType.WARNING, "Start and end dates are required").showAndWait();
                e.consume();
                return;
            }
            if (endDatePicker.getValue().isBefore(startDatePicker.getValue())) {
                new Alert(Alert.AlertType.WARNING, "End date cannot be before start date").showAndWait();
                e.consume();
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            try {
                selected.setName(nameField.getText().trim());
                selected.setDescription(descriptionField.getText().trim());
                selected.setType(typeComboBox.getValue());
                selected.setStartDate(startDatePicker.getValue());
                selected.setEndDate(endDatePicker.getValue());
                selected.setStatus(statusComboBox.getValue());
                selected.setLocation(locationField.getText().trim());
                if (!capacityField.getText().trim().isBlank()) {
                    try {
                        selected.setCapacity(Integer.parseInt(capacityField.getText().trim()));
                    } catch (NumberFormatException ignored) {}
                }
                controller.updateEvent(selected, getCurrentAdminId());
                refresh();
                new Alert(Alert.AlertType.INFORMATION, "Event updated successfully").showAndWait();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Error updating event: " + ex.getMessage()).showAndWait();
            }
            return null;
        });

        dialog.showAndWait();
    }

    private void onDeleteClicked() {
        Event selected = eventsTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Please select an event to delete").showAndWait();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText("Delete Event");
        confirm.setContentText("Are you sure you want to cancel event ID " + selected.getId() + " (\"" + selected.getName() + "\")?\n" +
                "This will cancel all related sessions and may affect related records.");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                controller.deleteEvent(selected.getId(), getCurrentAdminId());
                refresh();
                new Alert(Alert.AlertType.INFORMATION, "Event cancelled successfully").showAndWait();
            } catch (Exception ex) {
                String msg = ex.getMessage();
                if (msg != null && (msg.toLowerCase().contains("foreign key") || msg.toLowerCase().contains("constraint"))) {
                    new Alert(Alert.AlertType.ERROR, "Cannot delete event: related records exist.").showAndWait();
                } else {
                    new Alert(Alert.AlertType.ERROR, "Error deleting event: " + msg).showAndWait();
                }
            }
        }
    }
}

