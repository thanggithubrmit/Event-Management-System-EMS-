package com.groupX.ems.view_controllers.systemadmin;

/**
 * @author 13
 */

import com.groupX.ems.controllers.SystemAdminController;
import com.groupX.ems.models.AuditLog;
import com.groupX.ems.view_models.SystemOverviewMetrics;
import javafx.collections.FXCollections;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class SysOverviewTabHelper {

    private final SystemAdminController controller;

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
        refresh();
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

    public void refresh() {
        if (controller == null) return;
        
        SystemOverviewMetrics metrics = controller.getOverviewMetrics();
        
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
            var recentLogs = controller.getRecentAuditLogs(10);
            recentActivityTableView.setItems(FXCollections.observableArrayList(recentLogs));
        }
    }
}

