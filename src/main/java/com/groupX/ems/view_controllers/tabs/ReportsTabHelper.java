package com.groupX.ems.view_controllers.tabs;

/**
 * @author 13
 */

import com.groupX.ems.controllers.EventAdminController;
import com.groupX.ems.utils.CsvExportUtil;
import com.groupX.ems.view_models.EventViewModel;
import com.groupX.ems.view_models.ReportRowViewModel;
import javafx.collections.FXCollections;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ReportsTabHelper {

    private final EventAdminController controller;

    private final ComboBox<String> reportTypeComboBox;
    private final ComboBox<EventViewModel> eventFilterForReportsComboBox;
    private final DatePicker reportDateFromPicker;
    private final DatePicker reportDateToPicker;
    private final TableView<ReportRowViewModel> reportTableView;
    private final TableColumn<ReportRowViewModel, String> reportCol1;
    private final TableColumn<ReportRowViewModel, String> reportCol2;
    private final TableColumn<ReportRowViewModel, String> reportCol3;

    private final Runnable reloadAllEventCombos;

    public ReportsTabHelper(EventAdminController controller,
                            ComboBox<String> reportTypeComboBox,
                            ComboBox<EventViewModel> eventFilterForReportsComboBox,
                            DatePicker reportDateFromPicker,
                            DatePicker reportDateToPicker,
                            TableView<ReportRowViewModel> reportTableView,
                            TableColumn<ReportRowViewModel, String> reportCol1,
                            TableColumn<ReportRowViewModel, String> reportCol2,
                            TableColumn<ReportRowViewModel, String> reportCol3,
                            Runnable reloadAllEventCombos) {
        this.controller = Objects.requireNonNull(controller);
        this.reportTypeComboBox = reportTypeComboBox;
        this.eventFilterForReportsComboBox = eventFilterForReportsComboBox;
        this.reportDateFromPicker = reportDateFromPicker;
        this.reportDateToPicker = reportDateToPicker;
        this.reportTableView = reportTableView;
        this.reportCol1 = reportCol1;
        this.reportCol2 = reportCol2;
        this.reportCol3 = reportCol3;
        this.reloadAllEventCombos = reloadAllEventCombos;
    }

    public void init() {
        if (reportTypeComboBox != null) {
            reportTypeComboBox.setItems(FXCollections.observableArrayList(
                    "Event Attendance",
                    "Session Occupancy",
                    "Ticket Usage"
            ));
            reportTypeComboBox.getSelectionModel().selectFirst();
        }

        configureEventCombo(eventFilterForReportsComboBox);

        if (reportCol1 != null) reportCol1.setCellValueFactory(c -> c.getValue().column1Property());
        if (reportCol2 != null) reportCol2.setCellValueFactory(c -> c.getValue().column2Property());
        if (reportCol3 != null) reportCol3.setCellValueFactory(c -> c.getValue().column3Property());
    }

    public void onGenerateReportClicked() {
        if (reportTypeComboBox == null || reportTableView == null) return;
        String type = reportTypeComboBox.getSelectionModel().getSelectedItem();
        EventViewModel ev = eventFilterForReportsComboBox != null ? eventFilterForReportsComboBox.getSelectionModel().getSelectedItem() : null;
        Long eventId = ev != null ? ev.getId() : null;
        var rows = controller.generateReport(type, eventId,
                reportDateFromPicker != null ? reportDateFromPicker.getValue() : null,
                reportDateToPicker != null ? reportDateToPicker.getValue() : null);
        reportTableView.setItems(FXCollections.observableArrayList(
                rows.stream().map(r -> new ReportRowViewModel(r.column1(), r.column2(), r.column3())).toList()
        ));
    }

    public void onRefreshReportsClicked() {
        if (reloadAllEventCombos != null) {
            reloadAllEventCombos.run();
        }
        // keep current report filters; user can re-generate
    }

    public void onExportCsvClicked() {
        if (reportTableView == null) return;
        if (reportTableView.getItems() == null || reportTableView.getItems().isEmpty()) {
            new Alert(Alert.AlertType.INFORMATION, "No report rows to export.").showAndWait();
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export report to CSV");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        java.io.File file = chooser.showSaveDialog(reportTableView.getScene().getWindow());
        if (file == null) return;
        try {
            List<String[]> data = new ArrayList<>();
            data.add(new String[]{"Column 1", "Column 2", "Column 3"});
            for (ReportRowViewModel r : reportTableView.getItems()) {
                data.add(new String[]{r.getColumn1(), r.getColumn2(), r.getColumn3()});
            }
            CsvExportUtil.writeCsv(Path.of(file.toURI()), data);
            new Alert(Alert.AlertType.INFORMATION, "Exported successfully.").showAndWait();
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Export failed: " + e.getMessage()).showAndWait();
        }
    }

    private void configureEventCombo(ComboBox<EventViewModel> combo) {
        if (combo == null) return;
        StringConverter<EventViewModel> converter = new StringConverter<>() {
            @Override
            public String toString(EventViewModel object) {
                return object != null ? object.getName() : "";
            }

            @Override
            public EventViewModel fromString(String string) {
                return null;
            }
        };
        combo.setConverter(converter);
        combo.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(EventViewModel item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : converter.toString(item));
            }
        });
        combo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(EventViewModel item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : converter.toString(item));
            }
        });
    }
}


