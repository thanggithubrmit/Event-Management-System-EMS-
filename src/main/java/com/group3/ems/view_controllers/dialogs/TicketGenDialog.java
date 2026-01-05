package com.group3.ems.view_controllers.dialogs;

/**
 * @author group3
 */

import com.group3.ems.models.enums.TicketType;
import javafx.collections.FXCollections;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.math.BigDecimal;

public class TicketGenDialog extends Dialog<TicketGenDialog.TicketGenConfig> {

    public record TicketGenConfig(TicketType type, BigDecimal price) {
    }

    private final ComboBox<TicketType> type = new ComboBox<>(FXCollections.observableArrayList(TicketType.values()));
    private final TextField price = new TextField();

    public TicketGenDialog() {
        setTitle("Generate Tickets");
        setHeaderText("Generate tickets from schedules (one per attendee per session)");
        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Ticket Type"), type);
        grid.addRow(1, new Label("Price"), price);
        getDialogPane().setContent(grid);

        type.getSelectionModel().select(TicketType.STANDARD);
        price.setPromptText("0.00");

        Button okBtn = (Button) getDialogPane().lookupButton(ButtonType.OK);
        okBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
            String p = price.getText() != null ? price.getText().trim() : "";
            if (p.isBlank()) {
                return;
            }
            try {
                BigDecimal bd = new BigDecimal(p);
                if (bd.compareTo(BigDecimal.ZERO) < 0) throw new NumberFormatException();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.WARNING, "Price must be a non-negative number (e.g., 0 or 25.00).").showAndWait();
                evt.consume();
            }
        });

        setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            BigDecimal bd = BigDecimal.ZERO;
            String p = price.getText() != null ? price.getText().trim() : "";
            if (!p.isBlank()) {
                bd = new BigDecimal(p);
            }
            return new TicketGenConfig(type.getSelectionModel().getSelectedItem(), bd);
        });
    }
}


