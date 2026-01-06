package com.group3.ems.view_controllers.systemadmin;

/**
 * @author group3
 */

import com.group3.ems.controllers.SystemAdminController;
import com.group3.ems.view_models.ReportRowViewModel;
import javafx.collections.FXCollections;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class SysReportsTabHelper {

    private final SystemAdminController controller;

    private final ComboBox<String> globalReportTypeComboBox;
    private final TableView<ReportRowViewModel> globalReportsTableView;
    private final TableColumn<ReportRowViewModel, String> globalReportCol1;
    private final TableColumn<ReportRowViewModel, String> globalReportCol2;
    private final TableColumn<ReportRowViewModel, String> globalReportCol3;

    public SysReportsTabHelper(SystemAdminController controller,
                               ComboBox<String> globalReportTypeComboBox,
                               TableView<ReportRowViewModel> globalReportsTableView,
                               TableColumn<ReportRowViewModel, String> globalReportCol1,
                               TableColumn<ReportRowViewModel, String> globalReportCol2,
                               TableColumn<ReportRowViewModel, String> globalReportCol3) {
        this.controller = Objects.requireNonNull(controller);
        this.globalReportTypeComboBox = globalReportTypeComboBox;
        this.globalReportsTableView = globalReportsTableView;
        this.globalReportCol1 = globalReportCol1;
        this.globalReportCol2 = globalReportCol2;
        this.globalReportCol3 = globalReportCol3;
    }

    public void init() {
        if (globalReportTypeComboBox != null) {
            globalReportTypeComboBox.setItems(FXCollections.observableArrayList(
                    "System Stats", "Role Distribution", "Event Statistics"));
        }

        if (globalReportCol1 != null) globalReportCol1.setCellValueFactory(c -> c.getValue().column1Property());
        if (globalReportCol2 != null) globalReportCol2.setCellValueFactory(c -> c.getValue().column2Property());
        if (globalReportCol3 != null) globalReportCol3.setCellValueFactory(c -> c.getValue().column3Property());
    }

    public void refresh() {
        onGenerateReportClicked();
    }

    public void onGenerateReportClicked() {
        if (controller == null || globalReportsTableView == null) return;
        
        String reportType = globalReportTypeComboBox != null 
                ? globalReportTypeComboBox.getValue() : null;
        if (reportType == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a report type").showAndWait();
            return;
        }

        List<ReportRowViewModel> rows;
        if ("System Stats".equals(reportType)) {
            com.group3.ems.view_models.ReportViewModel reportVm = controller.getSystemStats();
            String summary = reportVm.getSummary();
            // Split summary into lines for display
            String[] lines = summary.split("\n");
            rows = java.util.Arrays.stream(lines)
                    .filter(line -> !line.trim().isEmpty())
                    .map(line -> new ReportRowViewModel("", line.trim(), ""))
                    .toList();
            if (rows.isEmpty()) {
                rows = List.of(new ReportRowViewModel("System Stats", reportVm.getTitle(), reportVm.getSummary()));
            }
        } else {
            rows = List.of(new ReportRowViewModel("No data", "", ""));
        }
        
        globalReportsTableView.setItems(FXCollections.observableArrayList(rows));
    }

    public void onExportCsvClicked() {
        if (globalReportsTableView == null) return;
        if (globalReportsTableView.getItems() == null || globalReportsTableView.getItems().isEmpty()) {
            new Alert(Alert.AlertType.INFORMATION, "No report rows to export.").showAndWait();
            return;
        }

        String reportType = globalReportTypeComboBox != null ? globalReportTypeComboBox.getValue() : "report";
        String timestamp = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export report to CSV");
        chooser.setInitialFileName(reportType.toLowerCase().replace(" ", "_") + "_" + timestamp + ".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        java.io.File file = chooser.showSaveDialog(globalReportsTableView.getScene().getWindow());
        if (file == null) return;

        try {
            List<String[]> data = new ArrayList<>();
            data.add(new String[]{"Column 1", "Column 2", "Column 3"});
            for (ReportRowViewModel r : globalReportsTableView.getItems()) {
                data.add(new String[]{
                    r.getColumn1() != null ? r.getColumn1() : "",
                    r.getColumn2() != null ? r.getColumn2() : "",
                    r.getColumn3() != null ? r.getColumn3() : ""
                });
            }
            Path filePath = Path.of(file.toURI());
            Long actorId = com.group3.ems.utils.LocalStorageUtil.loadCurrentUser()
                    .map(com.group3.ems.utils.LocalStorageUtil.CurrentUserContext::personId)
                    .orElse(null);
            controller.exportReportToCsv(data, filePath, actorId, reportType, java.util.Map.of("reportType", reportType));
            new Alert(Alert.AlertType.INFORMATION, 
                    "Report exported successfully to:\n" + filePath.toAbsolutePath()).showAndWait();
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Export failed: " + e.getMessage()).showAndWait();
        }
    }
}

