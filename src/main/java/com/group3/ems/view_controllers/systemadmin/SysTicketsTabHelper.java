package com.group3.ems.view_controllers.systemadmin;

/**
 * @author group3
 */

import com.group3.ems.controllers.SystemAdminController;
import com.group3.ems.models.Ticket;
import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.models.enums.TicketType;
import com.group3.ems.utils.LocalStorageUtil;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class SysTicketsTabHelper {

    private static final Logger LOGGER = LoggerFactory.getLogger(SysTicketsTabHelper.class);

    private final SystemAdminController controller;
    private boolean isLoaded = false;
    private final TableView<Ticket> ticketsTableView;
    private final TableColumn<Ticket, Long> ticketIdCol;
    private final TableColumn<Ticket, Long> ticketSessionIdCol;
    private final TableColumn<Ticket, Long> ticketAttendeeIdCol;
    private final TableColumn<Ticket, String> ticketStatusCol;
    private final TableColumn<Ticket, String> ticketTypeCol;
    private final TableColumn<Ticket, String> ticketPriceCol;
    private final TextField searchField;
    private final ComboBox<TicketStatus> statusFilterComboBox;
    private final ComboBox<TicketType> typeFilterComboBox;
    private final Button searchButton;
    private final Button clearFiltersButton;
    private final Button refreshButton;
    private final Button createButton;
    private final Button editButton;
    private final Button deleteButton;

    public SysTicketsTabHelper(SystemAdminController controller,
                               TableView<Ticket> ticketsTableView,
                               TableColumn<Ticket, Long> ticketIdCol,
                               TableColumn<Ticket, Long> ticketSessionIdCol,
                               TableColumn<Ticket, Long> ticketAttendeeIdCol,
                               TableColumn<Ticket, String> ticketStatusCol,
                               TableColumn<Ticket, String> ticketTypeCol,
                               TableColumn<Ticket, String> ticketPriceCol,
                               TextField searchField,
                               ComboBox<TicketStatus> statusFilterComboBox,
                               ComboBox<TicketType> typeFilterComboBox,
                               Button searchButton,
                               Button clearFiltersButton,
                               Button refreshButton,
                               Button createButton,
                               Button editButton,
                               Button deleteButton) {
        this.controller = Objects.requireNonNull(controller);
        this.ticketsTableView = ticketsTableView;
        this.ticketIdCol = ticketIdCol;
        this.ticketSessionIdCol = ticketSessionIdCol;
        this.ticketAttendeeIdCol = ticketAttendeeIdCol;
        this.ticketStatusCol = ticketStatusCol;
        this.ticketTypeCol = ticketTypeCol;
        this.ticketPriceCol = ticketPriceCol;
        this.searchField = searchField;
        this.statusFilterComboBox = statusFilterComboBox;
        this.typeFilterComboBox = typeFilterComboBox;
        this.searchButton = searchButton;
        this.clearFiltersButton = clearFiltersButton;
        this.refreshButton = refreshButton;
        this.createButton = createButton;
        this.editButton = editButton;
        this.deleteButton = deleteButton;
    }

    public void init() {
        setupTable();
        setupFilters();
        setupButtons();
        // Don't refresh here - will be called async when tab is selected
    }

    public boolean isLoaded() {
        return isLoaded;
    }

    private void setupTable() {
        if (ticketIdCol != null) {
            ticketIdCol.setCellValueFactory(new PropertyValueFactory<>("id"));
            ticketIdCol.setSortable(true);
        }
        if (ticketSessionIdCol != null) {
            ticketSessionIdCol.setCellValueFactory(new PropertyValueFactory<>("sessionId"));
            ticketSessionIdCol.setSortable(true);
        }
        if (ticketAttendeeIdCol != null) {
            ticketAttendeeIdCol.setCellValueFactory(new PropertyValueFactory<>("attendeeId"));
            ticketAttendeeIdCol.setSortable(true);
        }
        if (ticketStatusCol != null) {
            ticketStatusCol.setCellValueFactory(c -> {
                return new javafx.beans.property.SimpleStringProperty(
                        c.getValue().getStatus() != null ? c.getValue().getStatus().name() : "");
            });
            ticketStatusCol.setSortable(true);
        }
        if (ticketTypeCol != null) {
            ticketTypeCol.setCellValueFactory(c -> {
                return new javafx.beans.property.SimpleStringProperty(
                        c.getValue().getType() != null ? c.getValue().getType().name() : "");
            });
            ticketTypeCol.setSortable(true);
        }
        if (ticketPriceCol != null) {
            ticketPriceCol.setCellValueFactory(c -> {
                return new javafx.beans.property.SimpleStringProperty(
                        c.getValue().getPrice() != null ? c.getValue().getPrice().toString() : "");
            });
            ticketPriceCol.setSortable(true);
        }
        if (ticketsTableView != null) {
            ticketsTableView.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        }
    }

    private void setupFilters() {
        if (statusFilterComboBox != null) {
            statusFilterComboBox.getItems().addAll(TicketStatus.values());
            statusFilterComboBox.setPromptText("All Statuses");
        }
        if (typeFilterComboBox != null) {
            typeFilterComboBox.getItems().addAll(TicketType.values());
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
    }

    public void refreshAsync() {
        if (controller == null || ticketsTableView == null) return;

        Task<List<Ticket>> task = new Task<List<Ticket>>() {
            @Override
            protected List<Ticket> call() throws Exception {
                return controller.findAllTickets();
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    ticketsTableView.setItems(FXCollections.observableArrayList(getValue()));
                    isLoaded = true;
                });
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to refresh tickets", getException());
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR, 
                        "Failed to load tickets: " + getException().getMessage()).showAndWait();
                });
            }
        };

        new Thread(task).start();
    }

    public void refresh() {
        refreshAsync();
    }

    public void applyFilters() {
        if (controller == null || ticketsTableView == null) return;
        String searchText = searchField != null ? searchField.getText() : null;
        TicketStatus status = statusFilterComboBox != null ? statusFilterComboBox.getValue() : null;
        TicketType type = typeFilterComboBox != null ? typeFilterComboBox.getValue() : null;

        Task<List<Ticket>> task = new Task<List<Ticket>>() {
            @Override
            protected List<Ticket> call() throws Exception {
                return controller.filterTickets(searchText, status, type);
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    ticketsTableView.setItems(FXCollections.observableArrayList(getValue()));
                });
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to filter tickets", getException());
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR, 
                        "Failed to filter tickets: " + getException().getMessage()).showAndWait();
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
        Dialog<Ticket> dialog = new Dialog<>();
        dialog.setTitle("Create Ticket");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField sessionIdField = new TextField();
        TextField attendeeIdField = new TextField();
        ComboBox<TicketType> typeComboBox = new ComboBox<>(FXCollections.observableArrayList(TicketType.values()));
        TextField priceField = new TextField("0.00");
        ComboBox<TicketStatus> statusComboBox = new ComboBox<>(FXCollections.observableArrayList(TicketStatus.values()));
        statusComboBox.getSelectionModel().select(TicketStatus.ACTIVE);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Session ID:"), sessionIdField);
        grid.addRow(1, new Label("Attendee ID:"), attendeeIdField);
        grid.addRow(2, new Label("Type:"), typeComboBox);
        grid.addRow(3, new Label("Price:"), priceField);
        grid.addRow(4, new Label("Status:"), statusComboBox);
        dialog.getDialogPane().setContent(grid);

        typeComboBox.getSelectionModel().select(TicketType.STANDARD);

        Button okButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            if (sessionIdField.getText().trim().isBlank() || attendeeIdField.getText().trim().isBlank()) {
                new Alert(Alert.AlertType.WARNING, "Session ID and Attendee ID are required").showAndWait();
                e.consume();
                return;
            }
            try {
                Long.parseLong(sessionIdField.getText().trim());
                Long.parseLong(attendeeIdField.getText().trim());
            } catch (NumberFormatException ex) {
                new Alert(Alert.AlertType.WARNING, "IDs must be numbers").showAndWait();
                e.consume();
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            try {
                Ticket ticket = new Ticket();
                ticket.setSessionId(Long.parseLong(sessionIdField.getText().trim()));
                ticket.setAttendeeId(Long.parseLong(attendeeIdField.getText().trim()));
                ticket.setType(typeComboBox.getValue());
                ticket.setPrice(new BigDecimal(priceField.getText().trim()));
                ticket.setStatus(statusComboBox.getValue());
                controller.createTicket(ticket, getCurrentAdminId());
                refresh();
                new Alert(Alert.AlertType.INFORMATION, "Ticket created successfully").showAndWait();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Error creating ticket: " + ex.getMessage()).showAndWait();
            }
            return null;
        });

        dialog.showAndWait();
    }

    private void onEditClicked() {
        Ticket selected = ticketsTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a ticket to edit").showAndWait();
            return;
        }

        Dialog<Ticket> dialog = new Dialog<>();
        dialog.setTitle("Edit Ticket Status");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        ComboBox<TicketStatus> statusComboBox = new ComboBox<>(FXCollections.observableArrayList(TicketStatus.values()));
        statusComboBox.getSelectionModel().select(selected.getStatus());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Ticket ID:"), new Label(String.valueOf(selected.getId())));
        grid.addRow(1, new Label("Session ID:"), new Label(String.valueOf(selected.getSessionId())));
        grid.addRow(2, new Label("Attendee ID:"), new Label(String.valueOf(selected.getAttendeeId())));
        grid.addRow(3, new Label("Status:"), statusComboBox);
        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            try {
                controller.updateTicketStatus(selected.getId(), statusComboBox.getValue(), getCurrentAdminId());
                refresh();
                new Alert(Alert.AlertType.INFORMATION, "Ticket status updated successfully").showAndWait();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Error updating ticket: " + ex.getMessage()).showAndWait();
            }
            return null;
        });

        dialog.showAndWait();
    }

    private void onDeleteClicked() {
        Ticket selected = ticketsTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a ticket to delete").showAndWait();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText("Delete Ticket");
        confirm.setContentText("Are you sure you want to delete ticket ID " + selected.getId() + "?\n" +
                "This action cannot be undone and may affect related records.");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                controller.deleteTicket(selected.getId(), getCurrentAdminId());
                refresh();
                new Alert(Alert.AlertType.INFORMATION, "Ticket deleted successfully").showAndWait();
            } catch (Exception ex) {
                String msg = ex.getMessage();
                if (msg != null && (msg.toLowerCase().contains("foreign key") || msg.toLowerCase().contains("constraint"))) {
                    new Alert(Alert.AlertType.ERROR, "Cannot delete ticket: related records exist.").showAndWait();
                } else {
                    new Alert(Alert.AlertType.ERROR, "Error deleting ticket: " + msg).showAndWait();
                }
            }
        }
    }
}

