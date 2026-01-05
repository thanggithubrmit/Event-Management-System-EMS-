package com.group3.ems.view_controllers.systemadmin;

/**
 * @author group3
 */

import com.group3.ems.controllers.SystemAdminController;
import com.group3.ems.models.AuditLog;
import com.group3.ems.view_models.SystemOverviewMetrics;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

public class SysOverviewTabHelper {

    private static final Logger LOGGER = LoggerFactory.getLogger(SysOverviewTabHelper.class);

    private final SystemAdminController controller;
    private boolean isLoaded = false;

    private final Label totalUsersLabel;
    private final Label totalEventsLabel;
    private final Label totalTicketsLabel;
    private final Label activeTicketsLabel;
    private final Label attendeesCountLabel;
    private final Label presentersCountLabel;
    private final Label eventAdminsCountLabel;
    private final Label systemAdminsCountLabel;
    private final Label scheduledEventsLabel;
    private final Label ongoingEventsLabel;
    private final Label completedEventsLabel;
    private final Label cancelledEventsLabel;

    private final TableView<AuditLog> recentActivityTableView;
    private final TableColumn<AuditLog, String> recentActivityTimestampCol;
    private final TableColumn<AuditLog, Long> recentActivityActorCol;
    private final TableColumn<AuditLog, String> recentActivityActionCol;
    private final TableColumn<AuditLog, String> recentActivityEntityTypeCol;
    private final TableColumn<AuditLog, Long> recentActivityEntityIdCol;
    private final TableColumn<AuditLog, String> recentActivityDetailsCol;

    public SysOverviewTabHelper(SystemAdminController controller,
                                Label totalUsersLabel,
                                Label totalEventsLabel,
                                Label totalTicketsLabel,
                                Label activeTicketsLabel,
                                Label attendeesCountLabel,
                                Label presentersCountLabel,
                                Label eventAdminsCountLabel,
                                Label systemAdminsCountLabel,
                                Label scheduledEventsLabel,
                                Label ongoingEventsLabel,
                                Label completedEventsLabel,
                                Label cancelledEventsLabel,
                                TableView<AuditLog> recentActivityTableView,
                                TableColumn<AuditLog, String> recentActivityTimestampCol,
                                TableColumn<AuditLog, Long> recentActivityActorCol,
                                TableColumn<AuditLog, String> recentActivityActionCol,
                                TableColumn<AuditLog, String> recentActivityEntityTypeCol,
                                TableColumn<AuditLog, Long> recentActivityEntityIdCol,
                                TableColumn<AuditLog, String> recentActivityDetailsCol) {
        this.controller = Objects.requireNonNull(controller);
        this.totalUsersLabel = totalUsersLabel;
        this.totalEventsLabel = totalEventsLabel;
        this.totalTicketsLabel = totalTicketsLabel;
        this.activeTicketsLabel = activeTicketsLabel;
        this.attendeesCountLabel = attendeesCountLabel;
        this.presentersCountLabel = presentersCountLabel;
        this.eventAdminsCountLabel = eventAdminsCountLabel;
        this.systemAdminsCountLabel = systemAdminsCountLabel;
        this.scheduledEventsLabel = scheduledEventsLabel;
        this.ongoingEventsLabel = ongoingEventsLabel;
        this.completedEventsLabel = completedEventsLabel;
        this.cancelledEventsLabel = cancelledEventsLabel;
        this.recentActivityTableView = recentActivityTableView;
        this.recentActivityTimestampCol = recentActivityTimestampCol;
        this.recentActivityActorCol = recentActivityActorCol;
        this.recentActivityActionCol = recentActivityActionCol;
        this.recentActivityEntityTypeCol = recentActivityEntityTypeCol;
        this.recentActivityEntityIdCol = recentActivityEntityIdCol;
        this.recentActivityDetailsCol = recentActivityDetailsCol;
    }

    public void init() {
        setupRecentActivityTable();
        // Don't refresh here - will be called async when tab is selected
    }

    public boolean isLoaded() {
        return isLoaded;
    }

    private void setupRecentActivityTable() {
        if (recentActivityTimestampCol != null) {
            recentActivityTimestampCol.setCellValueFactory(c -> {
                LocalDateTime createdAt = c.getValue().getCreatedAt();
                return new javafx.beans.property.SimpleStringProperty(
                        createdAt != null ? createdAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : "");
            });
        }
        if (recentActivityActorCol != null) {
            recentActivityActorCol.setCellValueFactory(new PropertyValueFactory<>("actorPersonId"));
        }
        if (recentActivityActionCol != null) {
            recentActivityActionCol.setCellValueFactory(new PropertyValueFactory<>("actionType"));
        }
        if (recentActivityEntityTypeCol != null) {
            recentActivityEntityTypeCol.setCellValueFactory(new PropertyValueFactory<>("entityType"));
        }
        if (recentActivityEntityIdCol != null) {
            recentActivityEntityIdCol.setCellValueFactory(new PropertyValueFactory<>("entityId"));
        }
        if (recentActivityDetailsCol != null) {
            recentActivityDetailsCol.setCellValueFactory(c -> {
                String details = c.getValue().getDetails();
                if (details != null && details.length() > 50) {
                    details = details.substring(0, 47) + "...";
                }
                return new javafx.beans.property.SimpleStringProperty(details != null ? details : "");
            });
        }
    }

    public void refreshAsync() {
        if (controller == null) return;

        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                // DB work happens in background thread
                SystemOverviewMetrics metrics = controller.getOverviewMetrics();
                List<AuditLog> recentLogs = controller.getRecentAuditLogs(10);

                // Update UI on JavaFX Application Thread
                Platform.runLater(() -> {
                    updateUI(metrics, recentLogs);
                    isLoaded = true;
                });
                return null;
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to refresh overview", getException());
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR, 
                        "Failed to load overview data: " + getException().getMessage()).showAndWait();
                });
            }
        };

        new Thread(task).start();
    }

    public void refresh() {
        // Synchronous version kept for backward compatibility if needed
        // But should use refreshAsync() instead
        refreshAsync();
    }

    private void updateUI(SystemOverviewMetrics metrics, List<AuditLog> recentLogs) {
        if (totalUsersLabel != null) totalUsersLabel.setText(String.valueOf(metrics.totalUsers()));
        if (totalEventsLabel != null) totalEventsLabel.setText(String.valueOf(metrics.totalEvents()));
        if (totalTicketsLabel != null) totalTicketsLabel.setText(String.valueOf(metrics.totalTickets()));
        if (activeTicketsLabel != null) activeTicketsLabel.setText(String.valueOf(metrics.activeTickets()));
        if (attendeesCountLabel != null) attendeesCountLabel.setText(String.valueOf(metrics.attendeesCount()));
        if (presentersCountLabel != null) presentersCountLabel.setText(String.valueOf(metrics.presentersCount()));
        if (eventAdminsCountLabel != null) eventAdminsCountLabel.setText(String.valueOf(metrics.eventAdminsCount()));
        if (systemAdminsCountLabel != null) systemAdminsCountLabel.setText(String.valueOf(metrics.systemAdminsCount()));
        if (scheduledEventsLabel != null) scheduledEventsLabel.setText(String.valueOf(metrics.scheduledEvents()));
        if (ongoingEventsLabel != null) ongoingEventsLabel.setText(String.valueOf(metrics.ongoingEvents()));
        if (completedEventsLabel != null) completedEventsLabel.setText(String.valueOf(metrics.completedEvents()));
        if (cancelledEventsLabel != null) cancelledEventsLabel.setText(String.valueOf(metrics.cancelledEvents()));

        // Load recent activity
        if (recentActivityTableView != null) {
            recentActivityTableView.setItems(FXCollections.observableArrayList(recentLogs));
        }
    }
}

