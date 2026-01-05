package com.group3.ems.view_controllers.systemadmin;

/**
 * @author group3
 */

import com.group3.ems.controllers.SystemAdminController;
import com.group3.ems.models.AuditLog;
import com.group3.ems.services.SystemAdminService;
import com.group3.ems.utils.CsvExportUtil;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class SysAuditTabHelper {

    private static final Logger LOGGER = LoggerFactory.getLogger(SysAuditTabHelper.class);

    private final SystemAdminController controller;
    private boolean isLoaded = false;

    private final DatePicker auditLogDateFromPicker;
    private final DatePicker auditLogDateToPicker;
    private final TextField auditLogActorField;
    private final ComboBox<String> auditLogEntityTypeComboBox;
    private final ComboBox<String> auditLogActionTypeComboBox;
    private final TableView<AuditLog> auditLogsTableView;
    private final javafx.scene.control.Button exportCsvButton;
    private final TableColumn<AuditLog, Long> auditLogIdCol;
    private final TableColumn<AuditLog, String> auditLogTimestampCol;
    private final TableColumn<AuditLog, Long> auditLogActorCol;
    private final TableColumn<AuditLog, String> auditLogActionTypeCol;
    private final TableColumn<AuditLog, String> auditLogEntityTypeCol;
    private final TableColumn<AuditLog, Long> auditLogEntityIdCol;
    private final TableColumn<AuditLog, String> auditLogDetailsCol;

    public SysAuditTabHelper(SystemAdminController controller,
                             DatePicker auditLogDateFromPicker,
                             DatePicker auditLogDateToPicker,
                             TextField auditLogActorField,
                             ComboBox<String> auditLogEntityTypeComboBox,
                             ComboBox<String> auditLogActionTypeComboBox,
                             TableView<AuditLog> auditLogsTableView,
                             TableColumn<AuditLog, Long> auditLogIdCol,
                             TableColumn<AuditLog, String> auditLogTimestampCol,
                             TableColumn<AuditLog, Long> auditLogActorCol,
                             TableColumn<AuditLog, String> auditLogActionTypeCol,
                             TableColumn<AuditLog, String> auditLogEntityTypeCol,
                             TableColumn<AuditLog, Long> auditLogEntityIdCol,
                             TableColumn<AuditLog, String> auditLogDetailsCol,
                             javafx.scene.control.Button exportCsvButton) {
        this.controller = Objects.requireNonNull(controller);
        this.auditLogDateFromPicker = auditLogDateFromPicker;
        this.auditLogDateToPicker = auditLogDateToPicker;
        this.auditLogActorField = auditLogActorField;
        this.auditLogEntityTypeComboBox = auditLogEntityTypeComboBox;
        this.auditLogActionTypeComboBox = auditLogActionTypeComboBox;
        this.auditLogsTableView = auditLogsTableView;
        this.exportCsvButton = exportCsvButton;
        this.auditLogIdCol = auditLogIdCol;
        this.auditLogTimestampCol = auditLogTimestampCol;
        this.auditLogActorCol = auditLogActorCol;
        this.auditLogActionTypeCol = auditLogActionTypeCol;
        this.auditLogEntityTypeCol = auditLogEntityTypeCol;
        this.auditLogEntityIdCol = auditLogEntityIdCol;
        this.auditLogDetailsCol = auditLogDetailsCol;
    }

    public void init() {
        if (auditLogEntityTypeComboBox != null) {
            auditLogEntityTypeComboBox.setItems(FXCollections.observableArrayList(
                    "EVENT", "SESSION", "TICKET", "PERSON", "SCHEDULE"));
        }
        if (auditLogActionTypeComboBox != null) {
            auditLogActionTypeComboBox.setItems(FXCollections.observableArrayList(
                    "PERSON_CREATED", "PERSON_UPDATED", "PERSON_DELETED", "PERSON_ROLE_CHANGED",
                    "EVENT_CREATED", "EVENT_UPDATED", "EVENT_DELETED",
                    "SESSION_CREATED", "SESSION_UPDATED", "SESSION_DELETED",
                    "TICKET_CREATED", "TICKET_UPDATED"));
        }

        if (auditLogIdCol != null) auditLogIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        if (auditLogTimestampCol != null) auditLogTimestampCol.setCellValueFactory(c -> {
            LocalDateTime createdAt = c.getValue().getCreatedAt();
            return new javafx.beans.property.SimpleStringProperty(
                    createdAt != null ? createdAt.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) : "");
        });
        if (auditLogActorCol != null) auditLogActorCol.setCellValueFactory(new PropertyValueFactory<>("actorPersonId"));
        if (auditLogActionTypeCol != null) auditLogActionTypeCol.setCellValueFactory(new PropertyValueFactory<>("actionType"));
        if (auditLogEntityTypeCol != null) auditLogEntityTypeCol.setCellValueFactory(new PropertyValueFactory<>("entityType"));
        if (auditLogEntityIdCol != null) auditLogEntityIdCol.setCellValueFactory(new PropertyValueFactory<>("entityId"));
        if (auditLogDetailsCol != null) auditLogDetailsCol.setCellValueFactory(c -> {
            String details = c.getValue().getDetails();
            if (details != null && details.length() > 100) {
                details = details.substring(0, 97) + "...";
            }
            return new javafx.beans.property.SimpleStringProperty(details != null ? details : "");
        });

        // Double-click to show full details
        if (auditLogsTableView != null) {
            auditLogsTableView.setRowFactory(tv -> {
                javafx.scene.control.TableRow<AuditLog> row = new javafx.scene.control.TableRow<>();
                row.setOnMouseClicked(event -> {
                    if (event.getClickCount() == 2 && !row.isEmpty()) {
                        AuditLog log = row.getItem();
                        showAuditLogDetails(log);
                    }
                });
                return row;
            });
        }

        // Don't refresh here - will be called async when tab is selected
    }

    public boolean isLoaded() {
        return isLoaded;
    }

    public void refreshAsync() {
        loadAuditLogsAsync();
    }

    public void refresh() {
        refreshAsync();
    }

    public void loadAuditLogsAsync() {
        if (controller == null || auditLogsTableView == null) return;
        
        LocalDate from = auditLogDateFromPicker != null ? auditLogDateFromPicker.getValue() : null;
        LocalDate to = auditLogDateToPicker != null ? auditLogDateToPicker.getValue() : null;
        Long actorId = null;
        try {
            String actorText = auditLogActorField != null ? auditLogActorField.getText() : null;
            if (actorText != null && !actorText.trim().isEmpty()) {
                actorId = Long.parseLong(actorText.trim());
            }
        } catch (NumberFormatException e) {
            // Ignore invalid actor ID
        }
        
        String entityType = auditLogEntityTypeComboBox != null 
                ? auditLogEntityTypeComboBox.getValue() : null;
        String actionType = auditLogActionTypeComboBox != null 
                ? auditLogActionTypeComboBox.getValue() : null;
        
        SystemAdminService.AuditLogFilter filter = new SystemAdminService.AuditLogFilter(
                actorId, from, to, entityType, actionType);

        Task<List<AuditLog>> task = new Task<List<AuditLog>>() {
            @Override
            protected List<AuditLog> call() throws Exception {
                return controller.findAuditLogs(filter);
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    auditLogsTableView.setItems(FXCollections.observableArrayList(getValue()));
                    isLoaded = true;
                });
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to load audit logs", getException());
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR, 
                        "Failed to load audit logs: " + getException().getMessage()).showAndWait();
                });
            }
        };

        new Thread(task).start();
    }

    public void loadAuditLogs() {
        loadAuditLogsAsync();
    }

    public void onClearFilters() {
        if (auditLogDateFromPicker != null) auditLogDateFromPicker.setValue(null);
        if (auditLogDateToPicker != null) auditLogDateToPicker.setValue(null);
        if (auditLogActorField != null) auditLogActorField.clear();
        if (auditLogEntityTypeComboBox != null) auditLogEntityTypeComboBox.getSelectionModel().clearSelection();
        if (auditLogActionTypeComboBox != null) auditLogActionTypeComboBox.getSelectionModel().clearSelection();
        loadAuditLogsAsync();
    }

    public void onExportCsvClicked() {
        if (auditLogsTableView == null) return;
        if (auditLogsTableView.getItems() == null || auditLogsTableView.getItems().isEmpty()) {
            new Alert(Alert.AlertType.INFORMATION, "No audit logs to export.").showAndWait();
            return;
        }

        String timestamp = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export audit logs to CSV");
        chooser.setInitialFileName("audit_logs_" + timestamp + ".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        java.io.File file = chooser.showSaveDialog(auditLogsTableView.getScene().getWindow());
        if (file == null) return;

        try {
            List<String[]> data = new ArrayList<>();
            data.add(new String[]{"timestamp", "actorId", "actionType", "entityType", "entityId", "details"});
            for (AuditLog log : auditLogsTableView.getItems()) {
                data.add(new String[]{
                    log.getCreatedAt() != null ? log.getCreatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) : "",
                    String.valueOf(log.getActorPersonId()),
                    log.getActionType() != null ? log.getActionType() : "",
                    log.getEntityType() != null ? log.getEntityType() : "",
                    String.valueOf(log.getEntityId()),
                    log.getDetails() != null ? log.getDetails() : ""
                });
            }
            Path filePath = Path.of(file.toURI());
            CsvExportUtil.writeCsv(filePath, data);
            new Alert(Alert.AlertType.INFORMATION, 
                    "Audit logs exported successfully to:\n" + filePath.toAbsolutePath()).showAndWait();
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Export failed: " + e.getMessage()).showAndWait();
        }
    }

    private void showAuditLogDetails(AuditLog log) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Audit Log Details");
        alert.setHeaderText("Audit Log #" + log.getId());
        
        StringBuilder content = new StringBuilder();
        content.append("Timestamp: ").append(log.getCreatedAt() != null 
                ? log.getCreatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) : "N/A").append("\n");
        content.append("Actor Person ID: ").append(log.getActorPersonId()).append("\n");
        content.append("Action Type: ").append(log.getActionType()).append("\n");
        content.append("Entity Type: ").append(log.getEntityType()).append("\n");
        content.append("Entity ID: ").append(log.getEntityId()).append("\n");
        content.append("Details: ").append(log.getDetails() != null ? log.getDetails() : "N/A");
        
        alert.setContentText(content.toString());
        alert.showAndWait();
    }
}

