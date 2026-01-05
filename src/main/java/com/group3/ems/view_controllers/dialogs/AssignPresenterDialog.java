package com.group3.ems.view_controllers.dialogs;

/**
 * @author group3
 */

import com.group3.ems.models.Person;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

public class AssignPresenterDialog extends Dialog<List<Person>> {
    private final TextField searchField = new TextField();
    private final ListView<Person> listView = new ListView<>();
    private final ObservableList<Person> master;

    public AssignPresenterDialog(List<Person> presenters) {
        setTitle("Assign Presenter(s)");
        setHeaderText("Select one or more presenters to assign");
        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        master = FXCollections.observableArrayList(presenters != null ? presenters : List.of());
        listView.setItems(FXCollections.observableArrayList(master));
        listView.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        listView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Person item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    return;
                }
                String name = item.getFullName() != null ? item.getFullName() : ("Presenter #" + item.getId());
                String username = item.getUsername() != null ? item.getUsername() : "";
                String email = item.getEmail() != null ? item.getEmail() : "";
                String suffix = !username.isBlank() ? (" • @" + username) : (!email.isBlank() ? (" • " + email) : "");
                setText(name + suffix);
            }
        });

        searchField.setPromptText("Search name / username / email...");
        HBox searchRow = new HBox(8, new Label("Search:"), searchField);
        HBox.setHgrow(searchField, Priority.ALWAYS);

        VBox root = new VBox(10, searchRow, listView);
        root.setPrefWidth(520);
        root.setPrefHeight(420);
        getDialogPane().setContent(root);

        searchField.textProperty().addListener((obs, old, val) -> applyFilter(val));
        applyFilter("");

        Button okBtn = (Button) getDialogPane().lookupButton(ButtonType.OK);
        okBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
            if (listView.getSelectionModel().getSelectedItems().isEmpty()) {
                new Alert(Alert.AlertType.WARNING, "Please select at least one presenter.").showAndWait();
                evt.consume();
            }
        });

        setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            return new java.util.ArrayList<>(listView.getSelectionModel().getSelectedItems());
        });
    }

    private void applyFilter(String query) {
        String q = query != null ? query.trim().toLowerCase() : "";
        if (q.isBlank()) {
            listView.setItems(FXCollections.observableArrayList(master));
            return;
        }
        List<Person> filtered = master.stream()
                .filter(p -> contains(p.getFullName(), q) || contains(p.getUsername(), q) || contains(p.getEmail(), q))
                .toList();
        listView.setItems(FXCollections.observableArrayList(filtered));
    }

    private boolean contains(String value, String q) {
        return value != null && value.toLowerCase().contains(q);
    }
}


