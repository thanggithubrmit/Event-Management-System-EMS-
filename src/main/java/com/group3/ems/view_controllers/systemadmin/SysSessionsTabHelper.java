package com.group3.ems.view_controllers.systemadmin;

/**
 * @author group3
 */

import com.group3.ems.controllers.SystemAdminController;
import com.group3.ems.models.Event;
import com.group3.ems.models.Person;
import com.group3.ems.models.Session;
import com.group3.ems.models.enums.SessionStatus;
import com.group3.ems.utils.LocalStorageUtil;
import com.group3.ems.utils.PriceFormatter;
import com.group3.ems.view_controllers.dialogs.AssignPresenterDialog;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class SysSessionsTabHelper {

    private static final Logger LOGGER = LoggerFactory.getLogger(SysSessionsTabHelper.class);

    private final SystemAdminController controller;
    private boolean isLoaded = false;
    private final TableView<Session> sessionsTableView;
    private final TableColumn<Session, Long> sessionIdCol;
    private final TableColumn<Session, String> sessionTitleCol;
    private final TableColumn<Session, Long> sessionEventIdCol;
    private final TableColumn<Session, String> sessionStatusCol;
    private final TableColumn<Session, Integer> sessionCapacityCol;
    private final TableColumn<Session, String> sessionBasePriceCol;
    private final TableColumn<Session, String> sessionVenueCol;
    private final TextField searchField;
    private final ComboBox<Event> eventFilterComboBox;
    private final ComboBox<SessionStatus> statusFilterComboBox;
    private final Button searchButton;
    private final Button clearFiltersButton;
    private final Button refreshButton;
    private final Button createButton;
    private final Button editButton;
    private final Button deleteButton;
    private final Button assignPresenterButton;
    private final Button removePresenterButton;

    public SysSessionsTabHelper(SystemAdminController controller,
                                TableView<Session> sessionsTableView,
                                TableColumn<Session, Long> sessionIdCol,
                                TableColumn<Session, String> sessionTitleCol,
                                TableColumn<Session, Long> sessionEventIdCol,
                                TableColumn<Session, String> sessionStatusCol,
                                TableColumn<Session, Integer> sessionCapacityCol,
                                TableColumn<Session, String> sessionBasePriceCol,
                                TableColumn<Session, String> sessionVenueCol,
                                TextField searchField,
                                ComboBox<Event> eventFilterComboBox,
                                ComboBox<SessionStatus> statusFilterComboBox,
                                Button searchButton,
                                Button clearFiltersButton,
                                Button refreshButton,
                                Button createButton,
                                Button editButton,
                                Button deleteButton,
                                Button assignPresenterButton,
                                Button removePresenterButton) {
        this.controller = Objects.requireNonNull(controller);
        this.sessionsTableView = sessionsTableView;
        this.sessionIdCol = sessionIdCol;
        this.sessionTitleCol = sessionTitleCol;
        this.sessionEventIdCol = sessionEventIdCol;
        this.sessionStatusCol = sessionStatusCol;
        this.sessionCapacityCol = sessionCapacityCol;
        this.sessionBasePriceCol = sessionBasePriceCol;
        this.sessionVenueCol = sessionVenueCol;
        this.searchField = searchField;
        this.eventFilterComboBox = eventFilterComboBox;
        this.statusFilterComboBox = statusFilterComboBox;
        this.searchButton = searchButton;
        this.clearFiltersButton = clearFiltersButton;
        this.refreshButton = refreshButton;
        this.createButton = createButton;
        this.editButton = editButton;
        this.deleteButton = deleteButton;
        this.assignPresenterButton = assignPresenterButton;
        this.removePresenterButton = removePresenterButton;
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
        if (sessionIdCol != null) {
            sessionIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
            sessionIdCol.setSortable(true);
        }
        if (sessionTitleCol != null) {
            sessionTitleCol.setCellValueFactory(new PropertyValueFactory<>("title"));
            sessionTitleCol.setSortable(true);
        }
        if (sessionEventIdCol != null) {
            sessionEventIdCol.setCellValueFactory(new PropertyValueFactory<>("eventId"));
            sessionEventIdCol.setSortable(true);
        }
        if (sessionStatusCol != null) {
            sessionStatusCol.setCellValueFactory(c -> {
                return new javafx.beans.property.SimpleStringProperty(
                        c.getValue().getStatus() != null ? c.getValue().getStatus().name() : "");
            });
            sessionStatusCol.setSortable(true);
        }
        if (sessionCapacityCol != null) {
            sessionCapacityCol.setCellValueFactory(new PropertyValueFactory<>("capacity"));
            sessionCapacityCol.setSortable(true);
        }
        if (sessionBasePriceCol != null) {
            sessionBasePriceCol.setCellValueFactory(c -> {
                BigDecimal bp = c.getValue().getBasePrice() != null ? c.getValue().getBasePrice() : BigDecimal.ZERO;
                return new javafx.beans.property.SimpleStringProperty(PriceFormatter.format(bp));
            });
            sessionBasePriceCol.setSortable(true);
        }
        if (sessionVenueCol != null) {
            sessionVenueCol.setCellValueFactory(new PropertyValueFactory<>("venue"));
            sessionVenueCol.setSortable(true);
        }
        if (sessionsTableView != null) {
            sessionsTableView.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        }
    }

    private void setupFilters() {
        if (eventFilterComboBox != null) {
            eventFilterComboBox.setConverter(new javafx.util.StringConverter<Event>() {
                @Override
                public String toString(Event event) {
                    return event == null ? "All Events" : event.getName() + " (ID: " + event.getId() + ")";
                }

                @Override
                public Event fromString(String string) {
                    return null;
                }
            });
            refreshEvents();
        }
        if (statusFilterComboBox != null) {
            statusFilterComboBox.getItems().addAll(SessionStatus.values());
            statusFilterComboBox.setPromptText("All Statuses");
        }
    }

    private void refreshEvents() {
        if (eventFilterComboBox != null) {
            Task<List<Event>> task = new Task<List<Event>>() {
                @Override
                protected List<Event> call() throws Exception {
                    return controller.findAllEvents();
                }

                @Override
                protected void succeeded() {
                    Platform.runLater(() -> {
                        eventFilterComboBox.getItems().clear();
                        eventFilterComboBox.getItems().addAll(getValue());
                    });
                }
            };
            new Thread(task).start();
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
        if (assignPresenterButton != null) {
            assignPresenterButton.setOnAction(e -> onAssignPresenterClicked());
        }
        if (removePresenterButton != null) {
            removePresenterButton.setOnAction(e -> onRemovePresenterClicked());
        }
    }

    private void onAssignPresenterClicked() {
        Session selected = sessionsTableView != null ? sessionsTableView.getSelectionModel().getSelectedItem() : null;
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Select a session first.").showAndWait();
            return;
        }

        // Match Event Admin UX: pick presenters from a searchable dialog (async load).
        Task<List<Person>> loadPresenters = new Task<>() {
            @Override
            protected List<Person> call() {
                return controller.findPresenters();
            }
        };
        loadPresenters.setOnSucceeded(ev -> Platform.runLater(() -> {
            List<Person> presenters = loadPresenters.getValue() != null ? loadPresenters.getValue() : List.of();
            if (presenters.isEmpty()) {
                new Alert(Alert.AlertType.INFORMATION, "No presenters found. Create a PRESENTER user first.").showAndWait();
                return;
            }
            AssignPresenterDialog dlg = new AssignPresenterDialog(presenters);
            dlg.showAndWait().ifPresent(selectedPresenters -> {
                Task<Void> assignTask = new Task<>() {
                    @Override
                    protected Void call() {
                        long adminId = getCurrentAdminId();
                        for (Person p : selectedPresenters) {
                            if (p == null) continue;
                            controller.assignPresenterToSession(selected.getId(), p.getId(), adminId);
                        }
                        return null;
                    }
                };
                assignTask.setOnSucceeded(done -> Platform.runLater(() -> {
                    new Alert(Alert.AlertType.INFORMATION, "Presenter(s) assigned successfully.").showAndWait();
                    refresh();
                }));
                assignTask.setOnFailed(done -> Platform.runLater(() ->
                        new Alert(Alert.AlertType.ERROR, "Failed to assign presenter(s): " + assignTask.getException().getMessage()).showAndWait()
                ));
                new Thread(assignTask).start();
            });
        }));
        loadPresenters.setOnFailed(ev -> Platform.runLater(() ->
                new Alert(Alert.AlertType.ERROR, "Failed to load presenters: " + loadPresenters.getException().getMessage()).showAndWait()
        ));
        new Thread(loadPresenters).start();
    }

    private void onRemovePresenterClicked() {
        Session selected = sessionsTableView != null ? sessionsTableView.getSelectionModel().getSelectedItem() : null;
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Select a session first.").showAndWait();
            return;
        }
        TextInputDialog d = new TextInputDialog();
        d.setTitle("Remove Presenter");
        d.setHeaderText("Remove Presenter from Session " + selected.getId());
        d.setContentText("Presenter ID:");
        d.showAndWait().ifPresent(raw -> {
            try {
                long presenterId = Long.parseLong(raw.trim());
                controller.removePresenterFromSession(selected.getId(), presenterId, getCurrentAdminId());
                new Alert(Alert.AlertType.INFORMATION, "Presenter removed successfully.").showAndWait();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Failed to remove presenter: " + (ex.getMessage() != null ? ex.getMessage() : "error")).showAndWait();
            }
        });
    }

    public void refreshAsync() {
        if (controller == null || sessionsTableView == null) return;

        Task<List<Session>> task = new Task<List<Session>>() {
            @Override
            protected List<Session> call() throws Exception {
                return controller.findAllSessions();
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    sessionsTableView.setItems(FXCollections.observableArrayList(getValue()));
                    refreshEvents();
                    isLoaded = true;
                });
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to refresh sessions", getException());
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR, 
                        "Failed to load sessions: " + getException().getMessage()).showAndWait();
                });
            }
        };

        new Thread(task).start();
    }

    public void refresh() {
        refreshAsync();
    }

    public void applyFilters() {
        if (controller == null || sessionsTableView == null) return;
        String searchText = searchField != null ? searchField.getText() : null;
        Long eventId = eventFilterComboBox != null && eventFilterComboBox.getValue() != null
                ? eventFilterComboBox.getValue().getId() : null;
        SessionStatus status = statusFilterComboBox != null ? statusFilterComboBox.getValue() : null;

        Task<List<Session>> task = new Task<List<Session>>() {
            @Override
            protected List<Session> call() throws Exception {
                return controller.filterSessions(searchText, eventId, status);
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    sessionsTableView.setItems(FXCollections.observableArrayList(getValue()));
                });
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to filter sessions", getException());
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR, 
                        "Failed to filter sessions: " + getException().getMessage()).showAndWait();
                });
            }
        };

        new Thread(task).start();
    }

    public void clearFilters() {
        if (searchField != null) searchField.clear();
        if (eventFilterComboBox != null) eventFilterComboBox.getSelectionModel().clearSelection();
        if (statusFilterComboBox != null) statusFilterComboBox.getSelectionModel().clearSelection();
        refreshAsync();
    }

    private long getCurrentAdminId() {
        return LocalStorageUtil.loadCurrentUser()
                .map(u -> u.personId())
                .orElseThrow(() -> new IllegalStateException("No logged-in user"));
    }

    private void onCreateClicked() {
        Dialog<Session> dialog = new Dialog<>();
        dialog.setTitle("Create Session");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField titleField = new TextField();
        TextArea descriptionField = new TextArea();
        descriptionField.setPrefRowCount(3);
        TextField eventIdField = new TextField();
        eventIdField.setPromptText("Event ID");
        DatePicker startDatePicker = new DatePicker();
        TextField startTimeField = new TextField();
        startTimeField.setPromptText("HH:mm");
        DatePicker endDatePicker = new DatePicker();
        TextField endTimeField = new TextField();
        endTimeField.setPromptText("HH:mm");
        TextField venueField = new TextField();
        TextField capacityField = new TextField();
        TextField basePriceField = new TextField("0.00");
        basePriceField.setPromptText("0.00");
        ComboBox<SessionStatus> statusComboBox = new ComboBox<>(FXCollections.observableArrayList(SessionStatus.values()));
        statusComboBox.getSelectionModel().select(SessionStatus.SCHEDULED);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Title:"), titleField);
        grid.addRow(1, new Label("Description:"), descriptionField);
        grid.addRow(2, new Label("Event ID:"), eventIdField);
        grid.addRow(3, new Label("Start Date:"), startDatePicker);
        grid.addRow(4, new Label("Start Time (HH:mm):"), startTimeField);
        grid.addRow(5, new Label("End Date:"), endDatePicker);
        grid.addRow(6, new Label("End Time (HH:mm):"), endTimeField);
        grid.addRow(7, new Label("Venue:"), venueField);
        grid.addRow(8, new Label("Capacity:"), capacityField);
        grid.addRow(9, new Label("Base Price (STANDARD):"), basePriceField);
        grid.addRow(10, new Label("Status:"), statusComboBox);
        grid.addRow(11, new Label("Note:"), new Label("Base price for STANDARD tickets. Other ticket types may apply discounts or surcharges."));
        dialog.getDialogPane().setContent(grid);

        Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            if (titleField.getText().trim().isBlank()) {
                new Alert(Alert.AlertType.WARNING, "Title is required").showAndWait();
                e.consume();
                return;
            }
            if (eventIdField.getText().trim().isBlank()) {
                new Alert(Alert.AlertType.WARNING, "Event ID is required").showAndWait();
                e.consume();
                return;
            }
            try {
                Long.parseLong(eventIdField.getText().trim());
            } catch (NumberFormatException ex) {
                new Alert(Alert.AlertType.WARNING, "Event ID must be a number").showAndWait();
                e.consume();
                return;
            }

            String bpText = basePriceField.getText() != null ? basePriceField.getText().trim() : "";
            if (!bpText.isBlank()) {
                try {
                    BigDecimal bp = new BigDecimal(bpText).setScale(2, RoundingMode.HALF_UP);
                    if (bp.compareTo(BigDecimal.ZERO) < 0) throw new NumberFormatException();
                } catch (Exception ex) {
                    new Alert(Alert.AlertType.WARNING, "Base price must be a non-negative number (e.g., 0 or 25.00)").showAndWait();
                    e.consume();
                }
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            try {
                Session session = new Session();
                session.setTitle(titleField.getText().trim());
                session.setDescription(descriptionField.getText().trim());
                session.setEventId(Long.parseLong(eventIdField.getText().trim()));
                if (startDatePicker.getValue() != null && !startTimeField.getText().trim().isBlank()) {
                    String[] timeParts = startTimeField.getText().trim().split(":");
                    session.setStartTime(LocalDateTime.of(startDatePicker.getValue(),
                            java.time.LocalTime.of(Integer.parseInt(timeParts[0]), Integer.parseInt(timeParts[1]))));
                }
                if (endDatePicker.getValue() != null && !endTimeField.getText().trim().isBlank()) {
                    String[] timeParts = endTimeField.getText().trim().split(":");
                    session.setEndTime(LocalDateTime.of(endDatePicker.getValue(),
                            java.time.LocalTime.of(Integer.parseInt(timeParts[0]), Integer.parseInt(timeParts[1]))));
                }
                session.setVenue(venueField.getText().trim());
                if (!capacityField.getText().trim().isBlank()) {
                    session.setCapacity(Integer.parseInt(capacityField.getText().trim()));
                }
                String bpText = basePriceField.getText() != null ? basePriceField.getText().trim() : "";
                BigDecimal bp = BigDecimal.ZERO;
                if (!bpText.isBlank()) {
                    bp = new BigDecimal(bpText);
                }
                if (bp.compareTo(BigDecimal.ZERO) < 0) {
                    bp = BigDecimal.ZERO;
                }
                session.setBasePrice(bp.setScale(2, RoundingMode.HALF_UP));
                session.setStatus(statusComboBox.getValue());
                controller.createSession(session, getCurrentAdminId());
                refresh();
                new Alert(Alert.AlertType.INFORMATION, "Session created successfully").showAndWait();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Error creating session: " + ex.getMessage()).showAndWait();
            }
            return null;
        });

        dialog.showAndWait();
    }

    private void onEditClicked() {
        Session selected = sessionsTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a session to edit").showAndWait();
            return;
        }

        Dialog<Session> dialog = new Dialog<>();
        dialog.setTitle("Edit Session");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField titleField = new TextField(selected.getTitle());
        TextArea descriptionField = new TextArea(selected.getDescription());
        descriptionField.setPrefRowCount(3);
        TextField eventIdField = new TextField(String.valueOf(selected.getEventId()));
        DatePicker startDatePicker = new DatePicker(selected.getStartTime() != null ? selected.getStartTime().toLocalDate() : null);
        TextField startTimeField = new TextField(selected.getStartTime() != null ? selected.getStartTime().toLocalTime().toString() : "");
        DatePicker endDatePicker = new DatePicker(selected.getEndTime() != null ? selected.getEndTime().toLocalDate() : null);
        TextField endTimeField = new TextField(selected.getEndTime() != null ? selected.getEndTime().toLocalTime().toString() : "");
        TextField venueField = new TextField(selected.getVenue());
        TextField capacityField = new TextField(String.valueOf(selected.getCapacity()));
        TextField basePriceField = new TextField(
                selected.getBasePrice() != null ? selected.getBasePrice().setScale(2, RoundingMode.HALF_UP).toPlainString() : "0.00"
        );
        basePriceField.setPromptText("0.00");
        ComboBox<SessionStatus> statusComboBox = new ComboBox<>(FXCollections.observableArrayList(SessionStatus.values()));
        statusComboBox.getSelectionModel().select(selected.getStatus());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Title:"), titleField);
        grid.addRow(1, new Label("Description:"), descriptionField);
        grid.addRow(2, new Label("Event ID:"), eventIdField);
        grid.addRow(3, new Label("Start Date:"), startDatePicker);
        grid.addRow(4, new Label("Start Time (HH:mm):"), startTimeField);
        grid.addRow(5, new Label("End Date:"), endDatePicker);
        grid.addRow(6, new Label("End Time (HH:mm):"), endTimeField);
        grid.addRow(7, new Label("Venue:"), venueField);
        grid.addRow(8, new Label("Capacity:"), capacityField);
        grid.addRow(9, new Label("Base Price (STANDARD):"), basePriceField);
        grid.addRow(10, new Label("Status:"), statusComboBox);
        grid.addRow(11, new Label("Note:"), new Label("Base price for STANDARD tickets. Other ticket types may apply discounts or surcharges."));
        dialog.getDialogPane().setContent(grid);

        Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            if (titleField.getText().trim().isBlank()) {
                new Alert(Alert.AlertType.WARNING, "Title is required").showAndWait();
                e.consume();
                return;
            }

            String bpText = basePriceField.getText() != null ? basePriceField.getText().trim() : "";
            if (!bpText.isBlank()) {
                try {
                    BigDecimal bp = new BigDecimal(bpText).setScale(2, RoundingMode.HALF_UP);
                    if (bp.compareTo(BigDecimal.ZERO) < 0) throw new NumberFormatException();
                } catch (Exception ex) {
                    new Alert(Alert.AlertType.WARNING, "Base price must be a non-negative number (e.g., 0 or 25.00)").showAndWait();
                    e.consume();
                }
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            try {
                selected.setTitle(titleField.getText().trim());
                selected.setDescription(descriptionField.getText().trim());
                selected.setEventId(Long.parseLong(eventIdField.getText().trim()));
                if (startDatePicker.getValue() != null && !startTimeField.getText().trim().isBlank()) {
                    String[] timeParts = startTimeField.getText().trim().split(":");
                    selected.setStartTime(LocalDateTime.of(startDatePicker.getValue(),
                            java.time.LocalTime.of(Integer.parseInt(timeParts[0]), Integer.parseInt(timeParts[1]))));
                }
                if (endDatePicker.getValue() != null && !endTimeField.getText().trim().isBlank()) {
                    String[] timeParts = endTimeField.getText().trim().split(":");
                    selected.setEndTime(LocalDateTime.of(endDatePicker.getValue(),
                            java.time.LocalTime.of(Integer.parseInt(timeParts[0]), Integer.parseInt(timeParts[1]))));
                }
                selected.setVenue(venueField.getText().trim());
                if (!capacityField.getText().trim().isBlank()) {
                    selected.setCapacity(Integer.parseInt(capacityField.getText().trim()));
                }
                String bpText = basePriceField.getText() != null ? basePriceField.getText().trim() : "";
                BigDecimal bp = BigDecimal.ZERO;
                if (!bpText.isBlank()) {
                    bp = new BigDecimal(bpText);
                }
                if (bp.compareTo(BigDecimal.ZERO) < 0) {
                    bp = BigDecimal.ZERO;
                }
                selected.setBasePrice(bp.setScale(2, RoundingMode.HALF_UP));
                selected.setStatus(statusComboBox.getValue());
                controller.updateSession(selected, getCurrentAdminId());
                refresh();
                new Alert(Alert.AlertType.INFORMATION, "Session updated successfully").showAndWait();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Error updating session: " + ex.getMessage()).showAndWait();
            }
            return null;
        });

        dialog.showAndWait();
    }

    private void onDeleteClicked() {
        Session selected = sessionsTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a session to delete").showAndWait();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText("Delete Session");
        confirm.setContentText("Are you sure you want to cancel session ID " + selected.getId() + " (\"" + selected.getTitle() + "\")?\n" +
                "This action cannot be undone and may affect related records.");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                controller.deleteSession(selected.getId(), getCurrentAdminId());
                refresh();
                new Alert(Alert.AlertType.INFORMATION, "Session cancelled successfully").showAndWait();
            } catch (Exception ex) {
                String msg = ex.getMessage();
                if (msg != null && (msg.toLowerCase().contains("foreign key") || msg.toLowerCase().contains("constraint"))) {
                    new Alert(Alert.AlertType.ERROR, "Cannot delete session: related records exist.").showAndWait();
                } else {
                    new Alert(Alert.AlertType.ERROR, "Error deleting session: " + msg).showAndWait();
                }
            }
        }
    }
}

