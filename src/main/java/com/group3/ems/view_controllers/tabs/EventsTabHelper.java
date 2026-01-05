package com.group3.ems.view_controllers.tabs;

/**
 * @author group3
 */

import com.group3.ems.controllers.EventAdminController;
import com.group3.ems.models.Event;
import com.group3.ems.models.enums.EventStatus;
import com.group3.ems.models.enums.EventType;
import com.group3.ems.view_controllers.dialogs.EventEditDialog;
import com.group3.ems.view_models.EventViewModel;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class EventsTabHelper {

    private static final Logger LOGGER = LoggerFactory.getLogger(EventsTabHelper.class);

    private final EventAdminController controller;
    private boolean isLoaded = false;

    private final ComboBox<EventType> eventTypeFilterComboBox;
    private final ComboBox<EventStatus> eventStatusFilterComboBox;
    private final TextField eventSearchField;
    private final TableView<EventViewModel> eventsTableView;
    private final TableColumn<EventViewModel, String> eventNameCol;
    private final TableColumn<EventViewModel, String> eventTypeCol;
    private final TableColumn<EventViewModel, String> eventStartCol;
    private final TableColumn<EventViewModel, String> eventEndCol;
    private final TableColumn<EventViewModel, String> eventStatusCol;
    private final TableColumn<EventViewModel, String> eventLocationCol;

    private final Runnable reloadOverviewMetrics;
    private final Runnable reloadAllEventCombos;

    public EventsTabHelper(EventAdminController controller,
                           ComboBox<EventType> eventTypeFilterComboBox,
                           ComboBox<EventStatus> eventStatusFilterComboBox,
                           TextField eventSearchField,
                           TableView<EventViewModel> eventsTableView,
                           TableColumn<EventViewModel, String> eventNameCol,
                           TableColumn<EventViewModel, String> eventTypeCol,
                           TableColumn<EventViewModel, String> eventStartCol,
                           TableColumn<EventViewModel, String> eventEndCol,
                           TableColumn<EventViewModel, String> eventStatusCol,
                           TableColumn<EventViewModel, String> eventLocationCol,
                           Runnable reloadOverviewMetrics,
                           Runnable reloadAllEventCombos) {
        this.controller = Objects.requireNonNull(controller);
        this.eventTypeFilterComboBox = eventTypeFilterComboBox;
        this.eventStatusFilterComboBox = eventStatusFilterComboBox;
        this.eventSearchField = eventSearchField;
        this.eventsTableView = eventsTableView;
        this.eventNameCol = eventNameCol;
        this.eventTypeCol = eventTypeCol;
        this.eventStartCol = eventStartCol;
        this.eventEndCol = eventEndCol;
        this.eventStatusCol = eventStatusCol;
        this.eventLocationCol = eventLocationCol;
        this.reloadOverviewMetrics = reloadOverviewMetrics;
        this.reloadAllEventCombos = reloadAllEventCombos;
    }

    public void init() {
        if (eventTypeFilterComboBox != null) {
            eventTypeFilterComboBox.setItems(FXCollections.observableArrayList(EventType.values()));
        }
        if (eventStatusFilterComboBox != null) {
            eventStatusFilterComboBox.setItems(FXCollections.observableArrayList(EventStatus.values()));
        }
        configureEventColumns(eventNameCol, eventTypeCol, eventStartCol, eventEndCol, eventStatusCol, eventLocationCol);
    }

    public boolean isLoaded() {
        return isLoaded;
    }

    public void loadEventsForAdminAsync(EventType type, EventStatus status, String searchText) {
        if (eventsTableView == null) return;

        Task<List<EventViewModel>> task = new Task<List<EventViewModel>>() {
            @Override
            protected List<EventViewModel> call() throws Exception {
                return controller.findEventsForAdmin(type, status, searchText).stream()
                        .map(EventViewModel::fromEvent)
                        .toList();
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
                LOGGER.error("Failed to load events", getException());
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR,
                        "Failed to load events: " + getException().getMessage()).showAndWait();
                });
            }
        };
        new Thread(task).start();
    }

    public void loadEventsForAdmin(EventType type, EventStatus status, String searchText) {
        loadEventsForAdminAsync(type, status, searchText);
    }

    public void refreshAsync() {
        loadEventsForAdminAsync(
                eventTypeFilterComboBox != null ? eventTypeFilterComboBox.getValue() : null,
                eventStatusFilterComboBox != null ? eventStatusFilterComboBox.getValue() : null,
                eventSearchField != null ? eventSearchField.getText() : null
        );
        if (reloadAllEventCombos != null) {
            reloadAllEventCombos.run();
        }
    }

    public void onClearEventFiltersClicked() {
        if (eventTypeFilterComboBox != null) eventTypeFilterComboBox.getSelectionModel().clearSelection();
        if (eventStatusFilterComboBox != null) eventStatusFilterComboBox.getSelectionModel().clearSelection();
        if (eventSearchField != null) eventSearchField.clear();
        loadEventsForAdminAsync(null, null, null);
    }

    public void onRefreshEventsClicked() {
        refreshAsync();
    }

    public void onSearchEventsClicked() {
        loadEventsForAdminAsync(
                eventTypeFilterComboBox != null ? eventTypeFilterComboBox.getValue() : null,
                eventStatusFilterComboBox != null ? eventStatusFilterComboBox.getValue() : null,
                eventSearchField != null ? eventSearchField.getText() : null
        );
    }

    public void onAddEventClicked() {
        EventEditDialog dialog = new EventEditDialog(null);
        Optional<Event> result = dialog.showAndWait();
        result.ifPresent(e -> {
            Event created = controller.createEvent(e);
            // Upload image if provided
            byte[] imageData = dialog.getSelectedImageData();
            if (imageData != null && created != null && created.getId() > 0) {
                try {
                    controller.uploadEventImage(created.getId(), imageData, dialog.getImageDescription(), dialog.isSetAsPrimary());
                } catch (Exception ex) {
                    LOGGER.error("Failed to upload event image", ex);
                    Platform.runLater(() -> {
                        new Alert(Alert.AlertType.WARNING, "Event created but image upload failed: " + ex.getMessage()).showAndWait();
                    });
                }
            }
            loadEventsForAdminAsync(
                    eventTypeFilterComboBox != null ? eventTypeFilterComboBox.getValue() : null,
                    eventStatusFilterComboBox != null ? eventStatusFilterComboBox.getValue() : null,
                    eventSearchField != null ? eventSearchField.getText() : null
            );
            if (reloadOverviewMetrics != null) {
                reloadOverviewMetrics.run();
            }
        });
    }

    public void onEditEventClicked() {
        if (eventsTableView == null) return;
        EventViewModel selected = eventsTableView.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        EventEditDialog dialog = new EventEditDialog(selected);
        dialog.showAndWait().ifPresent(e -> {
            e.setId(selected.getId());
            Event updated = controller.updateEvent(e);
            // Upload image if provided
            byte[] imageData = dialog.getSelectedImageData();
            if (imageData != null && updated != null) {
                try {
                    controller.uploadEventImage(updated.getId(), imageData, dialog.getImageDescription(), dialog.isSetAsPrimary());
                } catch (Exception ex) {
                    LOGGER.error("Failed to upload event image", ex);
                    Platform.runLater(() -> {
                        new Alert(Alert.AlertType.WARNING, "Event updated but image upload failed: " + ex.getMessage()).showAndWait();
                    });
                }
            }
            loadEventsForAdminAsync(
                    eventTypeFilterComboBox != null ? eventTypeFilterComboBox.getValue() : null,
                    eventStatusFilterComboBox != null ? eventStatusFilterComboBox.getValue() : null,
                    eventSearchField != null ? eventSearchField.getText() : null
            );
        });
    }

    public void onDeleteEventClicked() {
        if (eventsTableView == null) return;
        EventViewModel selected = eventsTableView.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm delete");
        confirm.setHeaderText("Delete selected event?");
        confirm.setContentText("Event: " + selected.getName() + "\nThis may also affect its sessions and tickets.");
        Optional<ButtonType> decision = confirm.showAndWait();
        if (decision.isEmpty() || decision.get() != ButtonType.OK) {
            return;
        }
        controller.deleteEvents(List.of(selected.getId()));
        loadEventsForAdmin(
                eventTypeFilterComboBox != null ? eventTypeFilterComboBox.getValue() : null,
                eventStatusFilterComboBox != null ? eventStatusFilterComboBox.getValue() : null,
                eventSearchField != null ? eventSearchField.getText() : null
        );
        if (reloadOverviewMetrics != null) {
            reloadOverviewMetrics.run();
        }
    }

    private void configureEventColumns(TableColumn<EventViewModel, String> nameCol,
                                       TableColumn<EventViewModel, String> typeCol,
                                       TableColumn<EventViewModel, String> startCol,
                                       TableColumn<EventViewModel, String> endCol,
                                       TableColumn<EventViewModel, String> statusCol,
                                       TableColumn<EventViewModel, String> locationCol) {
        if (nameCol == null || typeCol == null || startCol == null || endCol == null || statusCol == null || locationCol == null) {
            return;
        }
        nameCol.setCellValueFactory(c -> c.getValue().nameProperty());
        typeCol.setCellValueFactory(c -> c.getValue().eventTypeProperty());
        startCol.setCellValueFactory(c -> c.getValue().startDateTextProperty());
        endCol.setCellValueFactory(c -> c.getValue().endDateTextProperty());
        statusCol.setCellValueFactory(c -> c.getValue().statusTextProperty());
        locationCol.setCellValueFactory(c -> c.getValue().locationProperty());
    }
}


