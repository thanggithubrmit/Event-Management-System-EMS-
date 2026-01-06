package com.group3.ems.view_controllers.systemadmin;

/**
 * @author group3
 */

import com.group3.ems.controllers.SystemAdminController;
import com.group3.ems.models.AuditLog;
import com.group3.ems.repositories.AuditLogRepository;
import com.group3.ems.utils.AuditActions;
import com.group3.ems.utils.LocalStorageUtil;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public class SysAuditTabHelper {

    private static final Logger LOGGER = LoggerFactory.getLogger(SysAuditTabHelper.class);
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SystemAdminController controller;
    private boolean isLoaded = false;

    private final DatePicker auditLogDateFromPicker;
    private final DatePicker auditLogDateToPicker;
    private final TextField auditLogActorField;
    private final ComboBox<String> auditLogEntityTypeComboBox;
    private final ComboBox<String> auditLogActionTypeComboBox;
    private final TextField auditLogEntityIdField;
    private final ProgressIndicator loadingIndicator;

    private final TableView<AuditLog> auditLogsTableView;
    private final TableColumn<AuditLog, Long> auditLogIdCol;
    private final TableColumn<AuditLog, String> auditLogTimestampCol;
    private final TableColumn<AuditLog, Long> auditLogActorCol;
    private final TableColumn<AuditLog, String> auditLogActionTypeCol;
    private final TableColumn<AuditLog, String> auditLogEntityTypeCol;
    private final TableColumn<AuditLog, Long> auditLogEntityIdCol;
    private final TableColumn<AuditLog, String> auditLogDetailsCol;
    private final TableColumn<AuditLog, Void> auditLogViewCol;

    // Cache resolved names for performance
    private final Map<Long, String> actorNameCache = new HashMap<>();
    private final Map<Long, String> personNameCache = new HashMap<>();
    private final Map<Long, String> eventNameCache = new HashMap<>();
    private final Map<Long, String> sessionTitleCache = new HashMap<>();

    // Store last query to support Refresh button
    private AuditLogRepository.AuditLogFilter lastFilter = new AuditLogRepository.AuditLogFilter(null, null, null, null, null, null);
    private String lastActorQuery = "";
    private int lastLimit = 200;
    private int lastOffset = 0;

    public SysAuditTabHelper(SystemAdminController controller,
                             DatePicker auditLogDateFromPicker,
                             DatePicker auditLogDateToPicker,
                             TextField auditLogActorField,
                             ComboBox<String> auditLogEntityTypeComboBox,
                             ComboBox<String> auditLogActionTypeComboBox,
                             TextField auditLogEntityIdField,
                             TableView<AuditLog> auditLogsTableView,
                             TableColumn<AuditLog, Long> auditLogIdCol,
                             TableColumn<AuditLog, String> auditLogTimestampCol,
                             TableColumn<AuditLog, Long> auditLogActorCol,
                             TableColumn<AuditLog, String> auditLogActionTypeCol,
                             TableColumn<AuditLog, String> auditLogEntityTypeCol,
                             TableColumn<AuditLog, Long> auditLogEntityIdCol,
                             TableColumn<AuditLog, String> auditLogDetailsCol,
                             TableColumn<AuditLog, Void> auditLogViewCol,
                             ProgressIndicator loadingIndicator) {
        this.controller = Objects.requireNonNull(controller);
        this.auditLogDateFromPicker = auditLogDateFromPicker;
        this.auditLogDateToPicker = auditLogDateToPicker;
        this.auditLogActorField = auditLogActorField;
        this.auditLogEntityTypeComboBox = auditLogEntityTypeComboBox;
        this.auditLogActionTypeComboBox = auditLogActionTypeComboBox;
        this.auditLogEntityIdField = auditLogEntityIdField;
        this.auditLogsTableView = auditLogsTableView;
        this.auditLogIdCol = auditLogIdCol;
        this.auditLogTimestampCol = auditLogTimestampCol;
        this.auditLogActorCol = auditLogActorCol;
        this.auditLogActionTypeCol = auditLogActionTypeCol;
        this.auditLogEntityTypeCol = auditLogEntityTypeCol;
        this.auditLogEntityIdCol = auditLogEntityIdCol;
        this.auditLogDetailsCol = auditLogDetailsCol;
        this.auditLogViewCol = auditLogViewCol;
        this.loadingIndicator = loadingIndicator;
    }

    public void init() {
        if (auditLogEntityTypeComboBox != null) {
            auditLogEntityTypeComboBox.setItems(FXCollections.observableArrayList(
                    "All",
                    "AUTH",
                    "PERSON",
                    "EVENT",
                    "SESSION",
                    "TICKET",
                    "SCHEDULE",
                    "EVENT_IMAGE",
                    "NOTIFICATION",
                    "REPORT",
                    "AUDIT_LOG"
            ));
        }
        if (auditLogActionTypeComboBox != null) {
            auditLogActionTypeComboBox.setItems(FXCollections.observableArrayList(buildActionTypeOptions()));
        }

        if (auditLogIdCol != null) auditLogIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        if (auditLogTimestampCol != null) {
            auditLogTimestampCol.setCellValueFactory(c -> {
                LocalDateTime createdAt = c.getValue().getCreatedAt();
                return new javafx.beans.property.SimpleStringProperty(createdAt != null ? TS.format(createdAt) : "");
            });
        }

        if (auditLogActorCol != null) {
            auditLogActorCol.setCellValueFactory(new PropertyValueFactory<>("actorPersonId"));
            auditLogActorCol.setCellFactory(col -> new TableCell<>() {
                @Override
                protected void updateItem(Long actorId, boolean empty) {
                    super.updateItem(actorId, empty);
                    if (empty) {
                        setText(null);
                        return;
                    }
                    if (actorId == null) {
                        setText("Unknown/Deleted Actor");
                        return;
                    }
                    String name = actorNameCache.get(actorId);
                    setText((name != null && !name.isBlank()) ? (name + " (ID: " + actorId + ")") : ("ID: " + actorId));
                }
            });
        }

        if (auditLogActionTypeCol != null) auditLogActionTypeCol.setCellValueFactory(new PropertyValueFactory<>("actionType"));
        if (auditLogEntityTypeCol != null) auditLogEntityTypeCol.setCellValueFactory(new PropertyValueFactory<>("entityType"));

        if (auditLogEntityIdCol != null) {
            auditLogEntityIdCol.setCellValueFactory(new PropertyValueFactory<>("entityId"));
            auditLogEntityIdCol.setCellFactory(col -> new TableCell<>() {
                @Override
                protected void updateItem(Long entityId, boolean empty) {
                    super.updateItem(entityId, empty);
                    if (empty) {
                        setText(null);
                        return;
                    }
                    AuditLog row = getTableRow() != null ? getTableRow().getItem() : null;
                    if (row == null || entityId == null) {
                        setText(entityId == null ? "" : String.valueOf(entityId));
                        return;
                    }
                    String name = resolveEntityName(row.getEntityType(), entityId);
                    if (name == null) {
                        setText("ID: " + entityId);
                    } else if (name.isBlank()) {
                        setText("ID: " + entityId + " (deleted)");
                    } else {
                        setText("ID: " + entityId + " (" + name + ")");
                    }
                }
            });
        }

        if (auditLogDetailsCol != null) {
            auditLogDetailsCol.setCellValueFactory(c -> {
                String details = c.getValue().getDetails();
                if (details != null && details.length() > 120) {
                    details = details.substring(0, 117) + "...";
                }
                return new javafx.beans.property.SimpleStringProperty(details != null ? details : "");
            });
        }

        // View button per row
        if (auditLogViewCol != null) {
            auditLogViewCol.setCellFactory(col -> new TableCell<>() {
                private final javafx.scene.control.Button btn = new javafx.scene.control.Button("View");
                {
                    btn.getStyleClass().add("btn-ghost");
                    btn.setOnAction(e -> {
                        AuditLog log = getTableRow() != null ? getTableRow().getItem() : null;
                        if (log != null) showAuditLogDetailsModal(log);
                    });
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    setGraphic(empty ? null : btn);
                }
            });
        }

        // Double click to view details too
        if (auditLogsTableView != null) {
            auditLogsTableView.setRowFactory(tv -> {
                TableRow<AuditLog> row = new TableRow<>();
                row.setOnMouseClicked(event -> {
                    if (event.getClickCount() == 2 && !row.isEmpty()) {
                        showAuditLogDetailsModal(row.getItem());
                    }
                });
                return row;
            });
            auditLogsTableView.setPlaceholder(new Label("Open the Audit Log tab to load the latest 200 entries."));
        }
    }

    public boolean isLoaded() {
        return isLoaded;
    }

    public void refreshAsync() {
        // Default load: latest 200 logs
        loadLatestAsync();
    }

    public void refresh() {
        refreshAsync();
    }

    private void loadLatestAsync() {
        lastFilter = new AuditLogRepository.AuditLogFilter(null, null, null, null, null, null);
        lastActorQuery = "";
        lastLimit = 200;
        lastOffset = 0;
        runQueryAsync(lastFilter, lastLimit, lastOffset, lastActorQuery);
    }

    public void loadAuditLogsAsync() {
        if (controller == null || auditLogsTableView == null) return;

        LocalDate from = auditLogDateFromPicker != null ? auditLogDateFromPicker.getValue() : null;
        LocalDate to = auditLogDateToPicker != null ? auditLogDateToPicker.getValue() : null;
        String actorQuery = auditLogActorField != null && auditLogActorField.getText() != null
                ? auditLogActorField.getText().trim()
                : "";

        String entityType = auditLogEntityTypeComboBox != null ? auditLogEntityTypeComboBox.getValue() : null;
        String actionType = auditLogActionTypeComboBox != null ? auditLogActionTypeComboBox.getValue() : null;

        Long entityId = null;
        try {
            String entityIdText = auditLogEntityIdField != null ? auditLogEntityIdField.getText() : null;
            if (entityIdText != null && !entityIdText.trim().isEmpty()) {
                entityId = Long.parseLong(entityIdText.trim());
            }
        } catch (Exception ignored) {
        }

        AuditLogRepository.AuditLogFilter filter = new AuditLogRepository.AuditLogFilter(
                null, // actor handled separately (supports keyword)
                normalizeComboValue(entityType),
                normalizeComboValue(actionType),
                entityId,
                from != null ? from.atStartOfDay() : null,
                to != null ? to.atTime(23, 59, 59) : null
        );

        lastFilter = filter;
        lastActorQuery = actorQuery;
        lastLimit = 200;
        lastOffset = 0;

        runQueryAsync(filter, lastLimit, lastOffset, actorQuery);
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
        if (auditLogEntityIdField != null) auditLogEntityIdField.clear();
        loadLatestAsync();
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

        Path filePath = Path.of(file.toURI());
        List<AuditLog> rows = new ArrayList<>(auditLogsTableView.getItems());
        Long actorId = LocalStorageUtil.loadCurrentUser().map(LocalStorageUtil.CurrentUserContext::personId).orElse(null);
        Map<String, Object> filters = buildFiltersMap(lastFilter, lastActorQuery);

        setLoading(true);
        Task<Path> task = new Task<>() {
            @Override
            protected Path call() {
                return controller.exportAuditLogsToCsv(rows, filePath, actorId, filters);
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    setLoading(false);
                    new Alert(Alert.AlertType.INFORMATION,
                            "Audit logs exported successfully to:\n" + getValue().toAbsolutePath()).showAndWait();
                });
            }

            @Override
            protected void failed() {
                LOGGER.error("Export audit logs failed", getException());
                Platform.runLater(() -> {
                    setLoading(false);
                    new Alert(Alert.AlertType.ERROR, "Export failed: " + getException().getMessage()).showAndWait();
                });
            }
        };
        new Thread(task).start();
    }

    private void runQueryAsync(AuditLogRepository.AuditLogFilter filter, int limit, int offset, String actorQuery) {
        if (auditLogsTableView == null) return;
        setLoading(true);
        auditLogsTableView.setPlaceholder(new Label("Loading audit logs..."));

        Task<List<AuditLog>> task = new Task<>() {
            @Override
            protected List<AuditLog> call() {
                List<AuditLog> logs;
                String aq = actorQuery != null ? actorQuery.trim() : "";
                if (aq.isBlank()) {
                    logs = controller.findAuditLogs(filter, limit, offset);
                } else {
                    Long actorId = tryParseLong(aq);
                    if (actorId != null) {
                        AuditLogRepository.AuditLogFilter f2 = new AuditLogRepository.AuditLogFilter(
                                actorId, filter.entityType(), filter.actionType(), filter.entityId(), filter.dateFrom(), filter.dateTo()
                        );
                        logs = controller.findAuditLogs(f2, limit, offset);
                    } else {
                        List<Long> actorIds = controller.searchPersonIdsByKeyword(aq, 25);
                        if (actorIds.isEmpty()) return List.of();
                        List<AuditLog> merged = new ArrayList<>();
                        for (Long id : actorIds) {
                            AuditLogRepository.AuditLogFilter f2 = new AuditLogRepository.AuditLogFilter(
                                    id, filter.entityType(), filter.actionType(), filter.entityId(), filter.dateFrom(), filter.dateTo()
                            );
                            merged.addAll(controller.findAuditLogs(f2, limit, 0));
                        }
                        logs = merged.stream()
                                .collect(Collectors.toMap(AuditLog::getId, l -> l, (a, b) -> a))
                                .values()
                                .stream()
                                .sorted(Comparator.<AuditLog, LocalDateTime>comparing(AuditLog::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                                        .thenComparing(AuditLog::getId, Comparator.reverseOrder()))
                                .limit(limit)
                                .toList();
                    }
                }

                warmNameCaches(logs);
                return logs;
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    setLoading(false);
                    auditLogsTableView.setItems(FXCollections.observableArrayList(getValue()));
                    isLoaded = true;
                });
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to load audit logs", getException());
                Platform.runLater(() -> {
                    setLoading(false);
                    auditLogsTableView.setPlaceholder(new Label("Error loading audit logs."));
                    new Alert(Alert.AlertType.ERROR, "Failed to load audit logs: " + getException().getMessage()).showAndWait();
                });
            }
        };

        new Thread(task).start();
    }

    private void warmNameCaches(List<AuditLog> logs) {
        if (logs == null || logs.isEmpty()) return;

        Set<Long> actorIds = logs.stream()
                .map(AuditLog::getActorPersonId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Set<Long> unresolvedActors = actorIds.stream()
                .filter(id -> !actorNameCache.containsKey(id))
                .collect(Collectors.toSet());
        if (!unresolvedActors.isEmpty()) {
            actorNameCache.putAll(controller.resolvePersonDisplayNamesByIds(new ArrayList<>(unresolvedActors)));
        }

        Map<String, Set<Long>> byType = new HashMap<>();
        for (AuditLog l : logs) {
            if (l.getEntityType() == null || l.getEntityId() == null) continue;
            byType.computeIfAbsent(l.getEntityType().toUpperCase(), k -> new HashSet<>()).add(l.getEntityId());
        }

        Set<Long> personIds = byType.getOrDefault("PERSON", Set.of()).stream()
                .filter(id -> !personNameCache.containsKey(id))
                .collect(Collectors.toSet());
        if (!personIds.isEmpty()) {
            personNameCache.putAll(controller.resolvePersonDisplayNamesByIds(new ArrayList<>(personIds)));
        }

        Set<Long> eventIds = byType.getOrDefault("EVENT", Set.of()).stream()
                .filter(id -> !eventNameCache.containsKey(id))
                .collect(Collectors.toSet());
        if (!eventIds.isEmpty()) {
            eventNameCache.putAll(controller.resolveEventNamesByIds(new ArrayList<>(eventIds)));
        }

        Set<Long> sessionIds = byType.getOrDefault("SESSION", Set.of()).stream()
                .filter(id -> !sessionTitleCache.containsKey(id))
                .collect(Collectors.toSet());
        if (!sessionIds.isEmpty()) {
            sessionTitleCache.putAll(controller.resolveSessionTitlesByIds(new ArrayList<>(sessionIds)));
        }
    }

    private String resolveEntityName(String entityType, Long entityId) {
        if (entityType == null || entityId == null) return null;
        String et = entityType.toUpperCase();
        return switch (et) {
            case "EVENT" -> eventNameCache.getOrDefault(entityId, "");
            case "SESSION" -> sessionTitleCache.getOrDefault(entityId, "");
            case "PERSON" -> personNameCache.getOrDefault(entityId, "");
            default -> null;
        };
    }

    private void showAuditLogDetailsModal(AuditLog log) {
        Dialog<Void> dlg = new Dialog<>();
        dlg.setTitle("Audit Log Details");
        dlg.getDialogPane().getButtonTypes().add(javafx.scene.control.ButtonType.CLOSE);

        String details = log.getDetails() != null ? log.getDetails() : "{}";
        TextArea area = new TextArea(prettyJson(details));
        area.setEditable(false);
        area.setWrapText(false);
        area.setPrefRowCount(18);

        Label header = new Label("Audit Log #" + log.getId()
                + " • " + (log.getActionType() != null ? log.getActionType() : "")
                + " • " + (log.getEntityType() != null ? log.getEntityType() : "")
                + " • " + (log.getCreatedAt() != null ? TS.format(log.getCreatedAt()) : ""));

        dlg.getDialogPane().setContent(new VBox(10, header, area));
        dlg.showAndWait();
    }

    private void setLoading(boolean loading) {
        if (loadingIndicator == null) return;
        Platform.runLater(() -> {
            loadingIndicator.setManaged(loading);
            loadingIndicator.setVisible(loading);
        });
    }

    private String normalizeComboValue(String v) {
        if (v == null) return null;
        String t = v.trim();
        if (t.isEmpty() || "All".equalsIgnoreCase(t)) return null;
        return t.toUpperCase();
    }

    private Long tryParseLong(String v) {
        try {
            return Long.parseLong(v);
        } catch (Exception e) {
            return null;
        }
    }

    private Map<String, Object> buildFiltersMap(AuditLogRepository.AuditLogFilter filter, String actorQuery) {
        Map<String, Object> m = new HashMap<>();
        if (filter == null) return m;
        m.put("dateFrom", filter.dateFrom() != null ? filter.dateFrom().toString() : null);
        m.put("dateTo", filter.dateTo() != null ? filter.dateTo().toString() : null);
        m.put("actor", actorQuery != null ? actorQuery : "");
        m.put("entityType", filter.entityType());
        m.put("actionType", filter.actionType());
        m.put("entityId", filter.entityId());
        return m;
    }

    private List<String> buildActionTypeOptions() {
        return List.of(
                "All",
                AuditActions.LOGIN_SUCCESS,
                AuditActions.LOGIN_FAILED,
                AuditActions.LOGOUT,
                AuditActions.ACCESS_DENIED,

                AuditActions.PERSON_CREATED,
                AuditActions.PERSON_UPDATED,
                AuditActions.PERSON_DELETED,
                AuditActions.PERSON_ROLE_CHANGED,
                AuditActions.PERSON_STATUS_CHANGED,

                AuditActions.EVENT_CREATED,
                AuditActions.EVENT_UPDATED,
                AuditActions.EVENT_DELETED,
                AuditActions.EVENT_STATUS_CHANGED,

                AuditActions.SESSION_CREATED,
                AuditActions.SESSION_UPDATED,
                AuditActions.SESSION_DELETED,
                AuditActions.SESSION_STATUS_CHANGED,
                AuditActions.SESSION_BASE_PRICE_UPDATED,

                AuditActions.TICKET_CREATED,
                AuditActions.TICKET_STATUS_CHANGED,
                AuditActions.TICKET_DELETED,

                AuditActions.ATTENDEE_REGISTER_SESSION,
                AuditActions.ATTENDEE_CANCEL_REGISTRATION,

                AuditActions.PRESENTER_ASSIGNED_TO_SESSION,
                AuditActions.PRESENTER_REMOVED_FROM_SESSION,

                AuditActions.EVENT_IMAGE_UPLOADED,
                AuditActions.EVENT_IMAGE_DELETED,
                AuditActions.EVENT_IMAGE_SET_PRIMARY,

                AuditActions.SESSION_MATERIAL_UPLOADED,
                AuditActions.SESSION_MATERIAL_DELETED,

                AuditActions.NOTIFICATION_CREATED,
                AuditActions.NOTIFICATION_MARKED_READ,
                AuditActions.NOTIFICATION_DELETED,

                AuditActions.EXPORT_REPORT,
                AuditActions.EXPORT_AUDIT_LOG,
                AuditActions.EXPORT_TICKETS,
                AuditActions.EXPORT_SCHEDULE
        );
    }

    private String prettyJson(String json) {
        if (json == null) return "";
        String trimmed = json.trim();
        if (trimmed.isEmpty()) return "";

        StringBuilder out = new StringBuilder(trimmed.length() + 64);
        int indent = 0;
        boolean inString = false;
        boolean escaped = false;

        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (inString) {
                out.append(c);
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            switch (c) {
                case '"' -> {
                    inString = true;
                    out.append(c);
                }
                case '{', '[' -> {
                    out.append(c).append('\n');
                    indent++;
                    out.append("  ".repeat(Math.max(0, indent)));
                }
                case '}', ']' -> {
                    out.append('\n');
                    indent = Math.max(0, indent - 1);
                    out.append("  ".repeat(Math.max(0, indent)));
                    out.append(c);
                }
                case ',' -> {
                    out.append(c).append('\n');
                    out.append("  ".repeat(Math.max(0, indent)));
                }
                case ':' -> out.append(": ");
                default -> {
                    if (!Character.isWhitespace(c)) out.append(c);
                }
            }
        }
        return out.toString();
    }
}

