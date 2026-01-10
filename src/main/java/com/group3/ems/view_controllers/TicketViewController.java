package com.group3.ems.view_controllers;

/**
 * @author group3
 */

import java.time.format.DateTimeFormatter;

import com.group3.ems.models.Event;
import com.group3.ems.models.Person;
import com.group3.ems.models.Session;
import com.group3.ems.models.Ticket;
import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.utils.PriceFormatter;
import com.group3.ems.utils.TicketUtils;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class TicketViewController {

    @FXML
    private Label eventNameLabel;
    @FXML
    private Label sessionTitleLabel;
    @FXML
    private Label sessionTimeLabel;
    @FXML
    private Label venueLabel;
    @FXML
    private Label attendeeNameLabel;
    @FXML
    private Label ticketTypeLabel;
    @FXML
    private Label priceLabel;
    @FXML
    private Label statusLabel;
    @FXML
    private Label ticketIdLabel;
    @FXML
    private ImageView qrCodeImageView;

    public void setTicketData(Ticket ticket, Event event, Session session, Person attendee) {
        if (ticket == null || event == null || session == null || attendee == null)
            return;

        eventNameLabel.setText(event.getName());
        sessionTitleLabel.setText(session.getTitle());

        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        sessionTimeLabel.setText("Time: " + session.getStartTime().format(dtf) + " - "
                + session.getEndTime().format(DateTimeFormatter.ofPattern("HH:mm")));

        venueLabel.setText("Venue: " + session.getVenue());

        attendeeNameLabel.setText(attendee.getFullName() + " (" + attendee.getEmail() + ")");
        ticketTypeLabel.setText("Type: " + ticket.getType());
        priceLabel.setText("Price: " + PriceFormatter.format(ticket.getPrice()));

        statusLabel.setText(ticket.getStatus().name());
        statusLabel.getStyleClass().removeAll("status-active", "status-cancelled");
        if (ticket.getStatus() == TicketStatus.CANCELLED) {
            statusLabel.getStyleClass().add("status-cancelled");
        } else {
            statusLabel.getStyleClass().add("status-active");
        }

        ticketIdLabel.setText("Ticket ID: #" + ticket.getId());

        Image qrImage = TicketUtils.generateJavaFXQRCode(ticket);
        if (qrImage != null) {
            qrCodeImageView.setImage(qrImage);
        }
    }

    @FXML
    private void handleClose() {
        Stage stage = (Stage) eventNameLabel.getScene().getWindow();
        stage.close();
    }
}