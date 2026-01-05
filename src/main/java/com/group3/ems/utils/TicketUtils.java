
package com.group3.ems.utils;

/**
 * @author group3
 */


import com.group3.ems.models.Event;
import com.group3.ems.models.Person;
import com.group3.ems.models.Session;
import com.group3.ems.models.Ticket;
import com.group3.ems.models.enums.TicketStatus;
import com.group3.ems.models.enums.TicketType;
import com.group3.ems.repositories.TicketRepository;

import com.itextpdf.io.image.ImageData;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import javafx.scene.image.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.layout.properties.VerticalAlignment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.stream.Stream;

public class TicketUtils {

    private static final Logger LOGGER = LoggerFactory.getLogger(TicketUtils.class);
    private static final String LOCAL_STORAGE_DIR = "localstorage"; // Folder name

    public static Ticket generateAutoTicket(TicketRepository ticketRepository, long attendeeId, long sessionId) {
        Ticket ticket = new Ticket();
        ticket.setAttendeeId(attendeeId);
        ticket.setSessionId(sessionId);
        ticket.setType(TicketType.STANDARD);
        ticket.setPrice(BigDecimal.ZERO);
        ticket.setStatus(TicketStatus.ACTIVE);
        try {
            Ticket createdTicket = ticketRepository.createTicket(ticket);
            LOGGER.info("Auto-generated ticket ID {} for Attendee {} Session {}", createdTicket.getId(), attendeeId,
                    sessionId);

            if (createdTicket.getQrCode() != null && createdTicket.getQrCode().getQrCodeData() != null) {
                saveQrToDisk(createdTicket);
            }
            return createdTicket;
        } catch (Exception e) {
            LOGGER.error("Failed to auto-generate ticket", e);
            throw new RuntimeException("Error generating ticket: " + e.getMessage());
        }
    }

    public static Image generateJavaFXQRCode(Ticket ticket) {
        if (ticket.getQrCode() == null || ticket.getQrCode().getQrCodeData() == null) {
            return null;
        }

        // If ticket is cancelled, generate a temporary "CANCELLED" image in memory
        if (ticket.getStatus() == TicketStatus.CANCELLED) {
            byte[] deadBytes = QRCodeGenerator.generateQRCodeImage("TICKET CANCELLED", 200, 200);
            return new Image(new ByteArrayInputStream(deadBytes));
        }

        return new Image(new ByteArrayInputStream(ticket.getQrCode().getQrCodeData()));
    }

    private static void saveQrToDisk(Ticket ticket) {
        try {
            Path dir = Paths.get(LOCAL_STORAGE_DIR);
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
            }

            String filename = "ticket_" + ticket.getId() + "_qr.png";
            Path filePath = dir.resolve(filename);

            Files.write(filePath, ticket.getQrCode().getQrCodeData());

            System.out.println(">>> QR CODE SAVED LOCALLY: " + filePath.toAbsolutePath());
        } catch (IOException e) {
            System.err.println("Failed to save QR image locally: " + e.getMessage());
        }
    }

    public static void invalidateQr(long ticketId) {
        try {
            Path dir = Paths.get(LOCAL_STORAGE_DIR);
            if (!Files.exists(dir))
                return;

            // 1. Delete old valid QR files for this ticket
            try (Stream<Path> stream = Files.list(dir)) {
                stream.filter(p -> p.getFileName().toString().startsWith("ticket_" + ticketId + "_"))
                        .forEach(p -> {
                            try {
                                Files.delete(p);
                                LOGGER.info("Deleted old QR: {}", p.getFileName());
                            } catch (IOException e) {
                                e.printStackTrace();
                            }
                        });
            }

            // 2. Generate "Dead" QR
            String message = "This ticket (ID: " + ticketId + ") has been CANCELLED.";
            byte[] deadQrBytes = QRCodeGenerator.generateQRCodeImage(message, 250, 250);

            if (deadQrBytes != null) {
                String filename = "ticket_" + ticketId + "_qr_CANCELLED.png";
                Path filePath = dir.resolve(filename);
                Files.write(filePath, deadQrBytes);
                System.out.println(">>> [QR UPDATED] Cancelled QR saved to: " + filePath.toAbsolutePath());
            }

        } catch (IOException e) {
            LOGGER.error("Failed to invalidate local QR code", e);
        }
    }

    public static void generateTicketImage(Ticket ticket, Event event, Session session, Person attendee) {
        int width = 600;
        int height = 350;

        BufferedImage bufferedImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = bufferedImage.createGraphics();

        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, width, height);

        g2d.setColor(new Color(33, 150, 243));
        g2d.setStroke(new BasicStroke(4));
        g2d.drawRect(5, 5, width - 10, height - 10);

        g2d.setColor(Color.BLACK);
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Font titleFont = new Font("Arial", Font.BOLD, 22);
        Font headerFont = new Font("Arial", Font.BOLD, 16);
        Font normalFont = new Font("Arial", Font.PLAIN, 14);
        Font smallFont = new Font("Arial", Font.ITALIC, 12);

        int leftMargin = 30;
        int currentY = 40;

        g2d.setFont(titleFont);
        g2d.drawString(event.getName(), leftMargin, currentY);
        currentY += 30;

        g2d.setFont(headerFont);
        g2d.drawString("Session: " + session.getTitle(), leftMargin, currentY);
        currentY += 25;

        g2d.setFont(normalFont);
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        g2d.drawString("Time: " + session.getStartTime().format(dtf) + " to "
                + session.getEndTime().format(DateTimeFormatter.ofPattern("HH:mm")), leftMargin, currentY);
        currentY += 20;
        g2d.drawString("Venue: " + session.getVenue(), leftMargin, currentY);
        currentY += 30;

        g2d.setColor(Color.GRAY);
        g2d.drawLine(leftMargin, currentY, width - leftMargin - 160, currentY);
        g2d.setColor(Color.BLACK);
        currentY += 25;

        g2d.setFont(headerFont);
        g2d.drawString("Attendee: " + attendee.getFullName(), leftMargin, currentY);
        currentY += 20;
        g2d.setFont(normalFont);
        g2d.drawString("Email: " + attendee.getEmail(), leftMargin, currentY);
        currentY += 30;

        g2d.drawString("Ticket ID: #" + ticket.getId(), leftMargin, currentY);
        currentY += 20;
        g2d.drawString("Type: " + ticket.getType(), leftMargin, currentY);
        currentY += 20;
        g2d.drawString("Price: $" + ticket.getPrice(), leftMargin, currentY);
        currentY += 20;

        g2d.setColor(ticket.getStatus() == TicketStatus.ACTIVE ? new Color(0, 128, 0) : Color.RED);
        g2d.setFont(headerFont);
        g2d.drawString("Status: " + ticket.getStatus(), leftMargin, currentY);

        try {
            byte[] qrBytes = ticket.getQrCode().getQrCodeData();
            if (qrBytes != null) {
                ByteArrayInputStream bis = new ByteArrayInputStream(qrBytes);
                BufferedImage qrImage = ImageIO.read(bis);
                g2d.drawImage(qrImage, width - 210, 60, 180, 180, null);
            }
        } catch (IOException e) {
            g2d.drawString("[QR Missing]", width - 150, 150);
        }

        g2d.setColor(Color.GRAY);
        g2d.setFont(smallFont);
        g2d.drawString("Generated by EMS System", width - 160, height - 15);

        g2d.dispose();
    }

    public static void generateTicketPDF(Ticket ticket, Event event, Session session, Person attendee) {
        try {
            File dir = new File(LOCAL_STORAGE_DIR);
            if (!dir.exists())
                dir.mkdirs();

            String dest = dir.getAbsolutePath() + File.separator + "ticket_" + ticket.getId() + ".pdf";
            PdfWriter writer = new PdfWriter(dest);
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf);

            // Outer Table (Border)
            Table outerTable = new Table(UnitValue.createPercentArray(1)).useAllAvailableWidth();
            outerTable.setBorder(new SolidBorder(new DeviceRgb(33, 150, 243), 2));

            // Inner Layout Table (2 Columns: Info & QR)
            Table layout = new Table(UnitValue.createPercentArray(new float[] { 70, 30 })).useAllAvailableWidth();
            layout.setBorder(null);

            // Left Cell: Text Info
            Cell infoCell = new Cell().setBorder(null).setPadding(10);

            infoCell.add(new Paragraph(event.getName()).setFontSize(20).setBold());
            infoCell.add(new Paragraph("Session: " + session.getTitle()).setFontSize(14).setBold());

            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
            infoCell.add(new Paragraph("Time: " + session.getStartTime().format(dtf) + " - "
                    + session.getEndTime().format(DateTimeFormatter.ofPattern("HH:mm"))).setFontSize(12));
            infoCell.add(new Paragraph("Venue: " + session.getVenue()).setFontSize(12));

            infoCell.add(new Paragraph("\nAttendee Details:").setBold().setUnderline());
            infoCell.add(new Paragraph("Name: " + attendee.getFullName()));
            infoCell.add(new Paragraph("Email: " + attendee.getEmail()));

            infoCell.add(new Paragraph("\nTicket Details:").setBold().setUnderline());
            infoCell.add(new Paragraph("ID: #" + ticket.getId()));
            infoCell.add(new Paragraph("Type: " + ticket.getType()));
            infoCell.add(new Paragraph("Price: $" + ticket.getPrice()));

            String statusColor = (ticket.getStatus() == TicketStatus.ACTIVE) ? "GREEN" : "RED";
            infoCell.add(new Paragraph("Status: " + ticket.getStatus()).setBold().setFontColor(
                    ticket.getStatus() == TicketStatus.ACTIVE ? new DeviceRgb(0, 128, 0) : new DeviceRgb(255, 0, 0)));

            layout.addCell(infoCell);

            // Right Cell: QR Code
            Cell qrCell = new Cell().setBorder(null).setVerticalAlignment(VerticalAlignment.MIDDLE)
                    .setTextAlignment(TextAlignment.CENTER);
            if (ticket.getQrCode() != null && ticket.getQrCode().getQrCodeData() != null) {
                ImageData imageData = ImageDataFactory.create(ticket.getQrCode().getQrCodeData());
                com.itextpdf.layout.element.Image qrImage = new com.itextpdf.layout.element.Image(imageData).setAutoScale(true);
                qrCell.add(qrImage);
            } else {
                qrCell.add(new Paragraph("[QR Missing]"));
            }
            layout.addCell(qrCell);

            // Add inner layout to outer border table
            Cell contentCell = new Cell().add(layout).setBorder(null);
            outerTable.addCell(contentCell);

            document.add(outerTable);

            // Footer
            document.add(new Paragraph("\nGenerated by EMS System").setFontSize(10).setItalic()
                    .setTextAlignment(TextAlignment.CENTER)
                    .setFontColor(com.itextpdf.kernel.colors.ColorConstants.GRAY));

            document.close();
            System.out.println(">>> [PDF TICKET SAVED] " + dest);

        } catch (Exception e) {
            LOGGER.error("Failed to generate PDF ticket", e);
        }
    }
}