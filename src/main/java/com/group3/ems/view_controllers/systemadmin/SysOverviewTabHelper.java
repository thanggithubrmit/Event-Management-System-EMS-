package com.group3.ems.view_controllers.systemadmin;

/**
 * @author group3
 */

import com.group3.ems.controllers.SystemAdminController;
import com.group3.ems.models.AuditLog;
import com.group3.ems.models.enums.EventStatus;
import com.group3.ems.models.enums.Role;
import com.group3.ems.view_models.SystemOverviewMetrics;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class SysOverviewTabHelper {

    private static final Logger LOGGER = LoggerFactory.getLogger(SysOverviewTabHelper.class);

    private final SystemAdminController controller;
    private boolean isLoaded = false;

    private final Label totalUsersLabel;
    private final Label totalEventsLabel;
    private final Label totalTicketsLabel;
    private final Label totalSessionsLabel;
    private final Label attendeesCountLabel;
    private final Label presentersCountLabel;
    private final Label eventAdminsCountLabel;
    private final Label systemAdminsCountLabel;
    private final Label scheduledEventsLabel;
    private final Label ongoingEventsLabel;
    private final Label completedEventsLabel;
    private final Label cancelledEventsLabel;

    private final PieChart eventsByStatusPieChart;
    private final BarChart<String, Number> usersByRoleBarChart;
    private final ProgressIndicator loadingIndicator;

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
                                Label totalSessionsLabel,
                                Label attendeesCountLabel,
                                Label presentersCountLabel,
                                Label eventAdminsCountLabel,
                                Label systemAdminsCountLabel,
                                Label scheduledEventsLabel,
                                Label ongoingEventsLabel,
                                Label completedEventsLabel,
                                Label cancelledEventsLabel,
                                PieChart eventsByStatusPieChart,
                                BarChart<String, Number> usersByRoleBarChart,
                                ProgressIndicator loadingIndicator,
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
        this.totalSessionsLabel = totalSessionsLabel;
        this.attendeesCountLabel = attendeesCountLabel;
        this.presentersCountLabel = presentersCountLabel;
        this.eventAdminsCountLabel = eventAdminsCountLabel;
        this.systemAdminsCountLabel = systemAdminsCountLabel;
        this.scheduledEventsLabel = scheduledEventsLabel;
        this.ongoingEventsLabel = ongoingEventsLabel;
        this.completedEventsLabel = completedEventsLabel;
        this.cancelledEventsLabel = cancelledEventsLabel;
        this.eventsByStatusPieChart = eventsByStatusPieChart;
        this.usersByRoleBarChart = usersByRoleBarChart;
        this.loadingIndicator = loadingIndicator;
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
        setupCharts();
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

        setLoading(true);
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() throws Exception {
                // DB work happens in background thread
                SystemOverviewMetrics metrics = controller.getOverviewMetrics();
                List<AuditLog> recentLogs = controller.getRecentAuditLogs(10);
                Map<EventStatus, Long> eventsByStatus = controller.getEventCountByStatus();
                Map<Role, Long> usersByRole = controller.getUserCountByRole();

                // Update UI on JavaFX Application Thread
                Platform.runLater(() -> {
                    updateUI(metrics, recentLogs, eventsByStatus, usersByRole);
                    isLoaded = true;
                    setLoading(false);
                });
                return null;
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to refresh overview", getException());
                Platform.runLater(() -> {
                    setLoading(false);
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

    private void updateUI(SystemOverviewMetrics metrics,
                          List<AuditLog> recentLogs,
                          Map<EventStatus, Long> eventsByStatus,
                          Map<Role, Long> usersByRole) {
        if (totalUsersLabel != null) totalUsersLabel.setText(String.valueOf(metrics.totalUsers()));
        if (totalEventsLabel != null) totalEventsLabel.setText(String.valueOf(metrics.totalEvents()));
        if (totalTicketsLabel != null) totalTicketsLabel.setText(String.valueOf(metrics.totalTickets()));
        if (totalSessionsLabel != null) totalSessionsLabel.setText(String.valueOf(metrics.totalSessions()));
        if (attendeesCountLabel != null) attendeesCountLabel.setText(String.valueOf(metrics.attendeesCount()));
        if (presentersCountLabel != null) presentersCountLabel.setText(String.valueOf(metrics.presentersCount()));
        if (eventAdminsCountLabel != null) eventAdminsCountLabel.setText(String.valueOf(metrics.eventAdminsCount()));
        if (systemAdminsCountLabel != null) systemAdminsCountLabel.setText(String.valueOf(metrics.systemAdminsCount()));
        if (scheduledEventsLabel != null) scheduledEventsLabel.setText(String.valueOf(metrics.scheduledEvents()));
        if (ongoingEventsLabel != null) ongoingEventsLabel.setText(String.valueOf(metrics.ongoingEvents()));
        if (completedEventsLabel != null) completedEventsLabel.setText(String.valueOf(metrics.completedEvents()));
        if (cancelledEventsLabel != null) cancelledEventsLabel.setText(String.valueOf(metrics.cancelledEvents()));

        updateEventsByStatusChart(eventsByStatus);
        updateUsersByRoleChart(usersByRole);

        if (recentActivityTableView != null) {
            recentActivityTableView.setItems(FXCollections.observableArrayList(recentLogs));
        }
    }

    private void setupCharts() {
        if (eventsByStatusPieChart != null) {
            eventsByStatusPieChart.setLegendVisible(true);
        }
        if (usersByRoleBarChart != null) {
            usersByRoleBarChart.setLegendVisible(false);
        }
        if (loadingIndicator != null) {
            loadingIndicator.setVisible(false);
            loadingIndicator.setManaged(false);
        }
    }

    private void updateEventsByStatusChart(Map<EventStatus, Long> map) {
        if (eventsByStatusPieChart == null) return;
        eventsByStatusPieChart.getData().clear();
        if (map == null || map.isEmpty()) return;

        // Fixed order for nicer UX
        List<EventStatus> order = List.of(EventStatus.SCHEDULED, EventStatus.ONGOING, EventStatus.COMPLETED, EventStatus.CANCELLED);
        for (EventStatus st : order) {
            long cnt = map.getOrDefault(st, 0L);
            if (cnt > 0) {
                eventsByStatusPieChart.getData().add(new PieChart.Data(st.name(), cnt));
            }
        }
    }

    private void updateUsersByRoleChart(Map<Role, Long> map) {
        if (usersByRoleBarChart == null) return;
        usersByRoleBarChart.getData().clear();
        if (map == null || map.isEmpty()) return;

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        List<Role> order = List.of(Role.ATTENDEE, Role.PRESENTER, Role.EVENT_ADMIN, Role.SYSTEM_ADMIN);
        List<String> categories = new java.util.ArrayList<>();
        for (Role role : order) {
            long cnt = map.getOrDefault(role, 0L);
            series.getData().add(new XYChart.Data<>(role.name(), cnt));
            categories.add(role.name());
        }
        usersByRoleBarChart.getData().add(series);

        // Avoid \"stuck\" tick labels on first render (especially on initial tab open)
        Platform.runLater(() -> {
            if (usersByRoleBarChart.getXAxis() instanceof CategoryAxis axis) {
                axis.setAutoRanging(false);
                axis.setCategories(FXCollections.observableArrayList(categories));
                axis.setTickLabelGap(4);
            }
            if (usersByRoleBarChart.getScene() != null) {
                usersByRoleBarChart.applyCss();
                usersByRoleBarChart.layout();
            }
        });
    }

    private void setLoading(boolean loading) {
        if (loadingIndicator == null) return;
        loadingIndicator.setManaged(loading);
        loadingIndicator.setVisible(loading);
    }
}

