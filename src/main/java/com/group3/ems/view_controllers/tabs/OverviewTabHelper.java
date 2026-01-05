package com.group3.ems.view_controllers.tabs;

/**
 * @author group3
 */

import com.group3.ems.controllers.EventAdminController;
import com.group3.ems.models.enums.EventStatus;
import com.group3.ems.models.enums.EventType;
import com.group3.ems.repositories.EventRepository;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.beans.property.SimpleStringProperty;
import javafx.concurrent.Task;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

public class OverviewTabHelper {

    private static final Logger LOGGER = LoggerFactory.getLogger(OverviewTabHelper.class);

    private final EventAdminController controller;
    private boolean isLoaded = false;

    private final Label totalEventsLabel;
    private final Label activeSessionsLabel;
    private final Label totalRegistrationsLabel;
    private final Label upcomingEventsLabel;

    private final ComboBox<EventType> overviewEventTypeFilterComboBox;
    private final ComboBox<EventStatus> overviewEventStatusFilterComboBox;
    private final TextField overviewEventSearchField;
    private final TableView<EventRepository.EventAdminOverviewRow> overviewEventsTableView;
    private final TableColumn<EventRepository.EventAdminOverviewRow, String> overviewEventIdCol;
    private final TableColumn<EventRepository.EventAdminOverviewRow, String> overviewEventNameCol;
    private final TableColumn<EventRepository.EventAdminOverviewRow, String> overviewEventTypeCol;
    private final TableColumn<EventRepository.EventAdminOverviewRow, String> overviewEventStatusCol;
    private final TableColumn<EventRepository.EventAdminOverviewRow, String> overviewEventStartCol;
    private final TableColumn<EventRepository.EventAdminOverviewRow, String> overviewEventEndCol;
    private final TableColumn<EventRepository.EventAdminOverviewRow, String> overviewEventLocationCol;
    private final TableColumn<EventRepository.EventAdminOverviewRow, String> overviewSessionCountCol;
    private final TableColumn<EventRepository.EventAdminOverviewRow, String> overviewRegistrationCountCol;
    private final TableColumn<EventRepository.EventAdminOverviewRow, String> overviewActiveTicketCountCol;
    private final TableColumn<EventRepository.EventAdminOverviewRow, String> overviewUsedTicketCountCol;
    private final TableColumn<EventRepository.EventAdminOverviewRow, String> overviewCancelledTicketCountCol;
    private final TableColumn<EventRepository.EventAdminOverviewRow, String> overviewPresenterCountCol;
    private final TableColumn<EventRepository.EventAdminOverviewRow, String> overviewTotalCapacityCol;
    private final TableColumn<EventRepository.EventAdminOverviewRow, String> overviewOccupancyPercentCol;

    private final Runnable reloadAllEventCombos;

    public OverviewTabHelper(EventAdminController controller,
                             Label totalEventsLabel,
                             Label activeSessionsLabel,
                             Label totalRegistrationsLabel,
                             Label upcomingEventsLabel,
                             ComboBox<EventType> overviewEventTypeFilterComboBox,
                             ComboBox<EventStatus> overviewEventStatusFilterComboBox,
                             TextField overviewEventSearchField,
                             TableView<EventRepository.EventAdminOverviewRow> overviewEventsTableView,
                             TableColumn<EventRepository.EventAdminOverviewRow, String> overviewEventIdCol,
                             TableColumn<EventRepository.EventAdminOverviewRow, String> overviewEventNameCol,
                             TableColumn<EventRepository.EventAdminOverviewRow, String> overviewEventTypeCol,
                             TableColumn<EventRepository.EventAdminOverviewRow, String> overviewEventStatusCol,
                             TableColumn<EventRepository.EventAdminOverviewRow, String> overviewEventStartCol,
                             TableColumn<EventRepository.EventAdminOverviewRow, String> overviewEventEndCol,
                             TableColumn<EventRepository.EventAdminOverviewRow, String> overviewEventLocationCol,
                             TableColumn<EventRepository.EventAdminOverviewRow, String> overviewSessionCountCol,
                             TableColumn<EventRepository.EventAdminOverviewRow, String> overviewRegistrationCountCol,
                             TableColumn<EventRepository.EventAdminOverviewRow, String> overviewActiveTicketCountCol,
                             TableColumn<EventRepository.EventAdminOverviewRow, String> overviewUsedTicketCountCol,
                             TableColumn<EventRepository.EventAdminOverviewRow, String> overviewCancelledTicketCountCol,
                             TableColumn<EventRepository.EventAdminOverviewRow, String> overviewPresenterCountCol,
                             TableColumn<EventRepository.EventAdminOverviewRow, String> overviewTotalCapacityCol,
                             TableColumn<EventRepository.EventAdminOverviewRow, String> overviewOccupancyPercentCol,
                             Runnable reloadAllEventCombos) {
        this.controller = Objects.requireNonNull(controller);
        this.totalEventsLabel = totalEventsLabel;
        this.activeSessionsLabel = activeSessionsLabel;
        this.totalRegistrationsLabel = totalRegistrationsLabel;
        this.upcomingEventsLabel = upcomingEventsLabel;
        this.overviewEventTypeFilterComboBox = overviewEventTypeFilterComboBox;
        this.overviewEventStatusFilterComboBox = overviewEventStatusFilterComboBox;
        this.overviewEventSearchField = overviewEventSearchField;
        this.overviewEventsTableView = overviewEventsTableView;
        this.overviewEventIdCol = overviewEventIdCol;
        this.overviewEventNameCol = overviewEventNameCol;
        this.overviewEventTypeCol = overviewEventTypeCol;
        this.overviewEventStartCol = overviewEventStartCol;
        this.overviewEventEndCol = overviewEventEndCol;
        this.overviewEventStatusCol = overviewEventStatusCol;
        this.overviewEventLocationCol = overviewEventLocationCol;
        this.overviewSessionCountCol = overviewSessionCountCol;
        this.overviewRegistrationCountCol = overviewRegistrationCountCol;
        this.overviewActiveTicketCountCol = overviewActiveTicketCountCol;
        this.overviewUsedTicketCountCol = overviewUsedTicketCountCol;
        this.overviewCancelledTicketCountCol = overviewCancelledTicketCountCol;
        this.overviewPresenterCountCol = overviewPresenterCountCol;
        this.overviewTotalCapacityCol = overviewTotalCapacityCol;
        this.overviewOccupancyPercentCol = overviewOccupancyPercentCol;
        this.reloadAllEventCombos = reloadAllEventCombos;
    }

    public void init() {
        if (overviewEventTypeFilterComboBox != null) {
            overviewEventTypeFilterComboBox.setItems(FXCollections.observableArrayList(EventType.values()));
        }
        if (overviewEventStatusFilterComboBox != null) {
            overviewEventStatusFilterComboBox.setItems(FXCollections.observableArrayList(EventStatus.values()));
        }
        configureOverviewColumns();
    }

    public boolean isLoaded() {
        return isLoaded;
    }

    public void loadOverviewMetricsAsync() {
        Task<EventAdminController.OverviewMetrics> task = new Task<EventAdminController.OverviewMetrics>() {
            @Override
            protected EventAdminController.OverviewMetrics call() throws Exception {
                return controller.getOverviewMetrics();
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    EventAdminController.OverviewMetrics m = getValue();
                    if (totalEventsLabel != null) totalEventsLabel.setText(String.valueOf(m.totalEvents()));
                    if (activeSessionsLabel != null) activeSessionsLabel.setText(String.valueOf(m.activeSessions()));
                    if (totalRegistrationsLabel != null) totalRegistrationsLabel.setText(String.valueOf(m.totalRegistrations()));
                    if (upcomingEventsLabel != null) upcomingEventsLabel.setText(String.valueOf(m.upcomingEvents()));
                });
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to load overview metrics", getException());
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR,
                        "Failed to load overview metrics: " + getException().getMessage()).showAndWait();
                });
            }
        };
        new Thread(task).start();
    }

    public void loadOverviewMetrics() {
        loadOverviewMetricsAsync();
    }

    public void loadOverviewEventsAsync(EventType type, EventStatus status, String searchText) {
        if (overviewEventsTableView == null) return;

        Task<List<EventRepository.EventAdminOverviewRow>> task = new Task<List<EventRepository.EventAdminOverviewRow>>() {
            @Override
            protected List<EventRepository.EventAdminOverviewRow> call() throws Exception {
                return controller.findEventAdminOverviewRows(type, status, searchText);
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    overviewEventsTableView.setItems(FXCollections.observableArrayList(getValue()));
                });
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to load overview events", getException());
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR,
                        "Failed to load overview events: " + getException().getMessage()).showAndWait();
                });
            }
        };
        new Thread(task).start();
    }

    public void loadOverviewEvents(EventType type, EventStatus status, String searchText) {
        loadOverviewEventsAsync(type, status, searchText);
    }

    public void refreshAsync() {
        loadOverviewMetricsAsync();
        onRefreshOverviewEventsClickedAsync();
        if (reloadAllEventCombos != null) {
            reloadAllEventCombos.run();
        }
        isLoaded = true;
    }


    public void onRefreshOverviewClicked() {
        refreshAsync();
    }

    public void onRefreshOverviewEventsClickedAsync() {
        loadOverviewEventsAsync(
                overviewEventTypeFilterComboBox != null ? overviewEventTypeFilterComboBox.getSelectionModel().getSelectedItem() : null,
                overviewEventStatusFilterComboBox != null ? overviewEventStatusFilterComboBox.getSelectionModel().getSelectedItem() : null,
                overviewEventSearchField != null ? overviewEventSearchField.getText() : null
        );
    }

    public void onRefreshOverviewEventsClicked() {
        onRefreshOverviewEventsClickedAsync();
    }

    public void onSearchOverviewEventsClicked() {
        onRefreshOverviewEventsClickedAsync();
    }

    public void onClearOverviewEventFiltersClicked() {
        if (overviewEventTypeFilterComboBox != null) overviewEventTypeFilterComboBox.getSelectionModel().clearSelection();
        if (overviewEventStatusFilterComboBox != null) overviewEventStatusFilterComboBox.getSelectionModel().clearSelection();
        if (overviewEventSearchField != null) overviewEventSearchField.clear();
        loadOverviewEventsAsync(null, null, null);
    }

    private void configureOverviewColumns() {
        if (overviewEventIdCol != null) overviewEventIdCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().id())));
        if (overviewEventNameCol != null) overviewEventNameCol.setCellValueFactory(c -> new SimpleStringProperty(safe(c.getValue().name())));
        if (overviewEventTypeCol != null) overviewEventTypeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().eventType() != null ? c.getValue().eventType().name() : ""));
        if (overviewEventStatusCol != null) overviewEventStatusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().status() != null ? c.getValue().status().name() : ""));
        if (overviewEventStartCol != null) overviewEventStartCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().startDate() != null ? c.getValue().startDate().toString() : ""));
        if (overviewEventEndCol != null) overviewEventEndCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().endDate() != null ? c.getValue().endDate().toString() : ""));
        if (overviewEventLocationCol != null) overviewEventLocationCol.setCellValueFactory(c -> new SimpleStringProperty(safe(c.getValue().location())));

        if (overviewSessionCountCol != null) overviewSessionCountCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().sessionCount())));
        if (overviewRegistrationCountCol != null) overviewRegistrationCountCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().registrationCount())));
        if (overviewActiveTicketCountCol != null) overviewActiveTicketCountCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().activeTicketCount())));
        if (overviewUsedTicketCountCol != null) overviewUsedTicketCountCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().usedTicketCount())));
        if (overviewCancelledTicketCountCol != null) overviewCancelledTicketCountCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().cancelledTicketCount())));
        if (overviewPresenterCountCol != null) overviewPresenterCountCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().presenterCount())));
        if (overviewTotalCapacityCol != null) overviewTotalCapacityCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().totalCapacity())));
        if (overviewOccupancyPercentCol != null) overviewOccupancyPercentCol.setCellValueFactory(c -> new SimpleStringProperty(String.format("%.2f", c.getValue().occupancyPercent())));
    }

    private String safe(String v) {
        return v == null ? "" : v;
    }
}


