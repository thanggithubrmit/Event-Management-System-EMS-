package com.group3.ems.view_controllers.dialogs;

/**
 * @author group3
 */

import com.group3.ems.models.Event;
import com.group3.ems.models.enums.EventStatus;
import com.group3.ems.models.enums.EventType;
import com.group3.ems.view_models.EventViewModel;
import javafx.collections.FXCollections;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

public class EventEditDialog extends Dialog<Event> {
    private final TextField name = new TextField();
    private final TextArea description = new TextArea();
    private final ComboBox<EventType> type = new ComboBox<>(FXCollections.observableArrayList(EventType.values()));
    private final DatePicker start = new DatePicker();
    private final DatePicker end = new DatePicker();
    private final ComboBox<EventStatus> status = new ComboBox<>(FXCollections.observableArrayList(EventStatus.values()));
    private final TextField location = new TextField();
    private final TextField capacity = new TextField();
    
    // Image upload fields
    private byte[] selectedImageData;
    private final TextField imageDescriptionField = new TextField();
    private final CheckBox setAsPrimaryCheckBox = new CheckBox("Set as primary image");
    private final ImageView imagePreview = new ImageView();
    private final Button selectImageButton = new Button("Select Image");
    private final Button clearImageButton = new Button("Clear");

    public EventEditDialog(EventViewModel existing) {
        setTitle(existing == null ? "Create Event" : "Edit Event");
        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Name"), name);
        grid.addRow(1, new Label("Description"), description);
        grid.addRow(2, new Label("Type"), type);
        grid.addRow(3, new Label("Start"), start);
        grid.addRow(4, new Label("End"), end);
        grid.addRow(5, new Label("Status"), status);
        grid.addRow(6, new Label("Location"), location);
        grid.addRow(7, new Label("Capacity"), capacity);
        
        // Image upload section
        VBox imageSection = new VBox(10);
        imageSection.getStyleClass().add("image-upload-section");
        
        Label imageLabel = new Label("Event Image:");
        HBox imageButtonBox = new HBox(10);
        selectImageButton.setOnAction(e -> selectImage());
        clearImageButton.setOnAction(e -> clearImage());
        clearImageButton.setDisable(true);
        imageButtonBox.getChildren().addAll(selectImageButton, clearImageButton);
        
        imagePreview.setFitWidth(200);
        imagePreview.setFitHeight(150);
        imagePreview.setPreserveRatio(true);
        imagePreview.setSmooth(true);
        imagePreview.setVisible(false);
        
        HBox imageDescriptionBox = new HBox(10);
        imageDescriptionBox.getChildren().addAll(new Label("Image Description:"), imageDescriptionField);
        imageDescriptionField.setPrefWidth(300);
        
        imageSection.getChildren().addAll(
            imageLabel,
            imageButtonBox,
            imagePreview,
            imageDescriptionBox,
            setAsPrimaryCheckBox
        );
        
        grid.addRow(8, new Label(""), imageSection);
        GridPane.setColumnSpan(imageSection, 2);
        
        getDialogPane().setContent(grid);

        if (existing != null) {
            name.setText(existing.getName());
            location.setText(existing.getLocation());
            description.setText(existing.getSubtitle());
            capacity.setText(String.valueOf(existing.getCapacity()));
            try {
                if (existing.getEventType() != null && !existing.getEventType().isBlank()) {
                    type.getSelectionModel().select(EventType.valueOf(existing.getEventType().trim().toUpperCase()));
                }
            } catch (Exception ignored) {
            }
            try {
                if (existing.getStatusText() != null && !existing.getStatusText().isBlank()) {
                    status.getSelectionModel().select(EventStatus.valueOf(existing.getStatusText().trim().toUpperCase()));
                }
            } catch (Exception ignored) {
            }
            try {
                if (existing.getStartDateText() != null && !existing.getStartDateText().isBlank()) {
                    start.setValue(java.time.LocalDate.parse(existing.getStartDateText().trim()));
                }
            } catch (Exception ignored) {
            }
            try {
                if (existing.getEndDateText() != null && !existing.getEndDateText().isBlank()) {
                    end.setValue(java.time.LocalDate.parse(existing.getEndDateText().trim()));
                }
            } catch (Exception ignored) {
            }
        }
        if (type.getSelectionModel().getSelectedItem() == null) type.getSelectionModel().selectFirst();
        if (status.getSelectionModel().getSelectedItem() == null) status.getSelectionModel().select(EventStatus.SCHEDULED);

        description.setPrefRowCount(3);
        description.setWrapText(true);

        Button okBtn = (Button) getDialogPane().lookupButton(ButtonType.OK);
        okBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
            String n = name.getText() != null ? name.getText().trim() : "";
            if (n.isBlank()) {
                new Alert(Alert.AlertType.WARNING, "Name is required.").showAndWait();
                evt.consume();
                return;
            }
            if (start.getValue() == null || end.getValue() == null) {
                new Alert(Alert.AlertType.WARNING, "Start and end dates are required.").showAndWait();
                evt.consume();
                return;
            }
            if (end.getValue().isBefore(start.getValue())) {
                new Alert(Alert.AlertType.WARNING, "End date cannot be before start date.").showAndWait();
                evt.consume();
                return;
            }
            String capText = capacity.getText() != null ? capacity.getText().trim() : "";
            if (!capText.isBlank()) {
                try {
                    int c = Integer.parseInt(capText);
                    if (c < 0) throw new NumberFormatException();
                } catch (Exception ex) {
                    new Alert(Alert.AlertType.WARNING, "Capacity must be a non-negative number.").showAndWait();
                    evt.consume();
                }
            }
        });

        setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            Event e = new Event();
            e.setName(name.getText() != null ? name.getText().trim() : null);
            e.setType(type.getSelectionModel().getSelectedItem());
            e.setStartDate(start.getValue());
            e.setEndDate(end.getValue());
            e.setStatus(status.getSelectionModel().getSelectedItem());
            e.setLocation(location.getText() != null ? location.getText().trim() : null);
            e.setDescription(description.getText() != null ? description.getText().trim() : null);
            String capText = capacity.getText() != null ? capacity.getText().trim() : "";
            e.setCapacity(capText.isBlank() ? 0 : Integer.parseInt(capText));
            return e;
        });
    }
    
    private void selectImage() {
        Window window = getDialogPane().getScene().getWindow();
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Event Image");
        fileChooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"),
            new FileChooser.ExtensionFilter("All Files", "*.*")
        );
        
        File selectedFile = fileChooser.showOpenDialog(window);
        if (selectedFile != null) {
            try {
                // Read file and validate size (10MB max)
                long fileSize = Files.size(selectedFile.toPath());
                if (fileSize > 10 * 1024 * 1024) {
                    new Alert(Alert.AlertType.WARNING, "Image file too large (max 10MB)").showAndWait();
                    return;
                }
                
                selectedImageData = Files.readAllBytes(selectedFile.toPath());
                
                // Show preview
                Image image = new Image(selectedFile.toURI().toString());
                imagePreview.setImage(image);
                imagePreview.setVisible(true);
                clearImageButton.setDisable(false);
                
                // Auto-fill description if empty
                if (imageDescriptionField.getText().isBlank()) {
                    imageDescriptionField.setText(selectedFile.getName());
                }
                
            } catch (IOException e) {
                new Alert(Alert.AlertType.ERROR, "Failed to read image file: " + e.getMessage()).showAndWait();
            }
        }
    }
    
    private void clearImage() {
        selectedImageData = null;
        imagePreview.setImage(null);
        imagePreview.setVisible(false);
        clearImageButton.setDisable(true);
        imageDescriptionField.clear();
        setAsPrimaryCheckBox.setSelected(false);
    }
    
    /**
     * Get the selected image data, if any.
     * @return image data bytes, or null if no image selected
     */
    public byte[] getSelectedImageData() {
        return selectedImageData;
    }
    
    /**
     * Get the image description.
     * @return description text, or empty string if none
     */
    public String getImageDescription() {
        return imageDescriptionField.getText() != null ? imageDescriptionField.getText().trim() : "";
    }
    
    /**
     * Check if the image should be set as primary.
     * @return true if set as primary checkbox is selected
     */
    public boolean isSetAsPrimary() {
        return setAsPrimaryCheckBox.isSelected();
    }
}


