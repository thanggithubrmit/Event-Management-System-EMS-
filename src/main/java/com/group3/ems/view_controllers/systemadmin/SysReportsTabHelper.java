package com.group3.ems.view_controllers.systemadmin;

/**
 * @author group3
 */

import com.group3.ems.controllers.SystemAdminController;
import com.group3.ems.view_models.reports.GlobalReportResult;
import com.group3.ems.view_models.reports.GlobalReportType;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class SysReportsTabHelper {

    private final SystemAdminController controller;

    private final ComboBox<GlobalReportType> reportTypeComboBox;
    private final DatePicker fromDatePicker;
    private final DatePicker toDatePicker;
    private final javafx.scene.control.Button last7Button;
    private final javafx.scene.control.Button last30Button;
    private final javafx.scene.control.Button last90Button;
    private final javafx.scene.control.Button allTimeButton;

    private final HBox kpiRow;
    private final Label emptyLabel;

    private final TableView<GlobalReportResult.SummaryRow> summaryTable;
    private final TableColumn<GlobalReportResult.SummaryRow, String> summaryMetricCol;
    private final TableColumn<GlobalReportResult.SummaryRow, String> summaryValueCol;

    private final PieChart pieChart1;
    private final PieChart pieChart2;
    private final BarChart<String, Number> barChart;
    private final LineChart<String, Number> lineChart;

    private final TableView<Map<String, Object>> detailsTable;

    private final VBox loadingOverlay;
    private final ProgressIndicator loadingIndicator;
    private final Label loadingLabel;

    public SysReportsTabHelper(SystemAdminController controller,
                               ComboBox<GlobalReportType> reportTypeComboBox,
                               DatePicker fromDatePicker,
                               DatePicker toDatePicker,
                               javafx.scene.control.Button last7Button,
                               javafx.scene.control.Button last30Button,
                               javafx.scene.control.Button last90Button,
                               javafx.scene.control.Button allTimeButton,
                               HBox kpiRow,
                               Label emptyLabel,
                               TableView<GlobalReportResult.SummaryRow> summaryTable,
                               TableColumn<GlobalReportResult.SummaryRow, String> summaryMetricCol,
                               TableColumn<GlobalReportResult.SummaryRow, String> summaryValueCol,
                               PieChart pieChart1,
                               PieChart pieChart2,
                               BarChart<String, Number> barChart,
                               LineChart<String, Number> lineChart,
                               TableView<Map<String, Object>> detailsTable,
                               VBox loadingOverlay,
                               ProgressIndicator loadingIndicator,
                               Label loadingLabel) {
        this.controller = Objects.requireNonNull(controller);
        this.reportTypeComboBox = reportTypeComboBox;
        this.fromDatePicker = fromDatePicker;
        this.toDatePicker = toDatePicker;
        this.last7Button = last7Button;
        this.last30Button = last30Button;
        this.last90Button = last90Button;
        this.allTimeButton = allTimeButton;
        this.kpiRow = kpiRow;
        this.emptyLabel = emptyLabel;
        this.summaryTable = summaryTable;
        this.summaryMetricCol = summaryMetricCol;
        this.summaryValueCol = summaryValueCol;
        this.pieChart1 = pieChart1;
        this.pieChart2 = pieChart2;
        this.barChart = barChart;
        this.lineChart = lineChart;
        this.detailsTable = detailsTable;
        this.loadingOverlay = loadingOverlay;
        this.loadingIndicator = loadingIndicator;
        this.loadingLabel = loadingLabel;
    }

    public void init() {
        if (reportTypeComboBox != null) {
            reportTypeComboBox.setItems(FXCollections.observableArrayList(GlobalReportType.values()));
        }

        if (summaryMetricCol != null) {
            summaryMetricCol.setCellValueFactory(c -> new SimpleStringProperty(
                    c.getValue() != null ? safe(c.getValue().metric()) : ""
            ));
        }
        if (summaryValueCol != null) {
            summaryValueCol.setCellValueFactory(c -> new SimpleStringProperty(
                    c.getValue() != null ? safe(c.getValue().value()) : ""
            ));
        }

        if (last7Button != null) last7Button.setOnAction(e -> applyQuickRange(7));
        if (last30Button != null) last30Button.setOnAction(e -> applyQuickRange(30));
        if (last90Button != null) last90Button.setOnAction(e -> applyQuickRange(90));
        if (allTimeButton != null) allTimeButton.setOnAction(e -> applyAllTime());

        setLoading(false, "Loading...");
        setEmptyState(true, "Select a report type and click Generate.");
        clearCharts();
        clearDetails();
    }

    public void refresh() {
        onGenerateReportClicked();
    }

    public void onGenerateReportClicked() {
        if (reportTypeComboBox == null) return;
        GlobalReportType reportType = reportTypeComboBox.getValue();
        if (reportType == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a report type.").showAndWait();
            return;
        }
        LocalDate from = fromDatePicker != null ? fromDatePicker.getValue() : null;
        LocalDate to = toDatePicker != null ? toDatePicker.getValue() : null;
        generateAsync(reportType, from, to);
    }

    public void onExportCsvClicked() {
        if (detailsTable == null || detailsTable.getItems() == null || detailsTable.getItems().isEmpty()) {
            new Alert(Alert.AlertType.INFORMATION, "No report rows to export.").showAndWait();
            return;
        }
        if (reportTypeComboBox == null || reportTypeComboBox.getValue() == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a report type.").showAndWait();
            return;
        }

        GlobalReportType reportType = reportTypeComboBox.getValue();
        String timestamp = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export report to CSV");
        chooser.setInitialFileName(reportType.name().toLowerCase() + "_" + timestamp + ".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        java.io.File file = chooser.showSaveDialog(detailsTable.getScene().getWindow());
        if (file == null) return;

        Path filePath = Path.of(file.toURI());
        Long actorId = com.group3.ems.utils.LocalStorageUtil.loadCurrentUser()
                .map(com.group3.ems.utils.LocalStorageUtil.CurrentUserContext::personId)
                .orElse(null);
        LocalDate from = fromDatePicker != null ? fromDatePicker.getValue() : null;
        LocalDate to = toDatePicker != null ? toDatePicker.getValue() : null;

        Task<Path> exportTask = new Task<>() {
            @Override
            protected Path call() {
                List<String[]> rows = buildCsvRowsFromDetailsTable();
                Map<String, Object> filters = Map.of(
                        "reportName", reportType.displayName(),
                        "fromDate", from != null ? from.toString() : null,
                        "toDate", to != null ? to.toString() : null
                );
                return controller.exportReportToCsv(rows, filePath, actorId, reportType.name(), filters);
            }
        };
        exportTask.setOnRunning(e -> setLoading(true, "Exporting..."));
        exportTask.setOnSucceeded(e -> {
            setLoading(false, "Loading...");
            new Alert(Alert.AlertType.INFORMATION,
                    "Report exported successfully to:\n" + exportTask.getValue().toAbsolutePath()).showAndWait();
        });
        exportTask.setOnFailed(e -> {
            setLoading(false, "Loading...");
            Throwable ex = exportTask.getException();
            new Alert(Alert.AlertType.ERROR, "Export failed: " + (ex != null ? ex.getMessage() : "Unknown error")).showAndWait();
        });
        new Thread(exportTask, "global-reports-export").start();
    }

    private void applyQuickRange(int days) {
        if (fromDatePicker == null || toDatePicker == null) return;
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(Math.max(1, days) - 1L);
        fromDatePicker.setValue(start);
        toDatePicker.setValue(end);
        onGenerateReportClicked();
    }

    private void applyAllTime() {
        if (fromDatePicker != null) fromDatePicker.setValue(null);
        if (toDatePicker != null) toDatePicker.setValue(null);
        onGenerateReportClicked();
    }

    private void generateAsync(GlobalReportType type, LocalDate from, LocalDate to) {
        Task<GlobalReportResult> task = new Task<>() {
            @Override
            protected GlobalReportResult call() {
                return controller.generateReport(type, from, to, Map.of());
            }
        };
        task.setOnRunning(e -> setLoading(true, "Loading report..."));
        task.setOnSucceeded(e -> {
            setLoading(false, "Loading...");
            GlobalReportResult result = task.getValue();
            renderResult(result);
        });
        task.setOnFailed(e -> {
            setLoading(false, "Loading...");
            Throwable ex = task.getException();
            new Alert(Alert.AlertType.ERROR, "Report generation failed: " + (ex != null ? ex.getMessage() : "Unknown error")).showAndWait();
        });
        new Thread(task, "global-reports-generate").start();
    }

    private void renderResult(GlobalReportResult result) {
        if (result == null) {
            setEmptyState(true, "No report data.");
            clearCharts();
            clearDetails();
            return;
        }

        renderKpis(result.kpis());
        renderSummary(result.summaryRows());
        renderCharts(result.charts());
        renderDetails(result.detailColumns(), result.detailRows());

        boolean hasRows = result.detailRows() != null && !result.detailRows().isEmpty();
        if (!hasRows) {
            setEmptyState(true, "No data for the selected date range.");
        } else {
            setEmptyState(false, "");
        }
    }

    private void renderKpis(List<GlobalReportResult.KpiItem> kpis) {
        if (kpiRow == null) return;
        kpiRow.getChildren().clear();
        if (kpis == null || kpis.isEmpty()) return;

        for (GlobalReportResult.KpiItem k : kpis) {
            VBox card = new VBox(6);
            card.getStyleClass().add("card");

            Label label = new Label(safe(k.label()));
            label.getStyleClass().add("section-title");

            Label value = new Label(safe(k.value()));
            value.getStyleClass().add("card-title");

            card.getChildren().addAll(label, value);
            HBox.setHgrow(card, Priority.ALWAYS);
            card.setMaxWidth(Double.MAX_VALUE);
            kpiRow.getChildren().add(card);
        }
    }

    private void renderSummary(List<GlobalReportResult.SummaryRow> rows) {
        if (summaryTable == null) return;
        summaryTable.setItems(FXCollections.observableArrayList(rows != null ? rows : List.of()));
    }

    private void renderCharts(GlobalReportResult.ChartBlock charts) {
        if (charts == null) {
            clearCharts();
            return;
        }

        renderPie(pieChart1, charts.pie1Title(), charts.pie1());
        renderPie(pieChart2, charts.pie2Title(), charts.pie2());
        renderBar(barChart, charts.barTitle(), charts.bar());
        renderLine(lineChart, charts.lineTitle(), charts.line());
    }

    private void clearCharts() {
        setChartVisible(pieChart1, false);
        setChartVisible(pieChart2, false);
        setChartVisible(barChart, false);
        setChartVisible(lineChart, false);
        if (pieChart1 != null) pieChart1.setData(FXCollections.observableArrayList());
        if (pieChart2 != null) pieChart2.setData(FXCollections.observableArrayList());
        if (barChart != null) barChart.getData().clear();
        if (lineChart != null) lineChart.getData().clear();
    }

    private void renderPie(PieChart chart, String title, List<GlobalReportResult.PieSlice> slices) {
        if (chart == null || title == null || slices == null || slices.isEmpty()) {
            setChartVisible(chart, false);
            return;
        }
        chart.setTitle(title);
        javafx.collections.ObservableList<PieChart.Data> data = FXCollections.observableArrayList();
        for (GlobalReportResult.PieSlice s : slices) {
            data.add(new PieChart.Data(safe(s.label()), s.value()));
        }
        chart.setData(data);
        setChartVisible(chart, true);
    }

    private void renderBar(BarChart<String, Number> chart, String title, List<GlobalReportResult.CategoryValue> items) {
        if (chart == null || title == null || items == null || items.isEmpty()) {
            setChartVisible(chart, false);
            return;
        }
        chart.setTitle(title);
        chart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (GlobalReportResult.CategoryValue i : items) {
            series.getData().add(new XYChart.Data<>(safe(i.category()), i.value()));
        }
        chart.getData().add(series);
        setChartVisible(chart, true);
    }

    private void renderLine(LineChart<String, Number> chart, String title, List<GlobalReportResult.TrendPoint> points) {
        if (chart == null || title == null || points == null || points.isEmpty()) {
            setChartVisible(chart, false);
            return;
        }
        chart.setTitle(title);
        chart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (GlobalReportResult.TrendPoint p : points) {
            String day = p.day() != null ? p.day().toString() : "";
            series.getData().add(new XYChart.Data<>(day, p.value()));
        }
        chart.getData().add(series);
        setChartVisible(chart, true);
    }

    private void renderDetails(List<GlobalReportResult.ColumnSpec> cols, List<Map<String, Object>> rows) {
        if (detailsTable == null) return;
        detailsTable.getColumns().clear();

        if (cols != null) {
            for (GlobalReportResult.ColumnSpec c : cols) {
                TableColumn<Map<String, Object>, String> col = new TableColumn<>(safe(c.header()));
                String key = c.key();
                col.setCellValueFactory(cell -> {
                    Map<String, Object> map = cell.getValue();
                    Object v = map != null ? map.get(key) : null;
                    return new SimpleStringProperty(v != null ? String.valueOf(v) : "");
                });
                col.setPrefWidth(180);
                detailsTable.getColumns().add(col);
            }
        }
        detailsTable.setItems(FXCollections.observableArrayList(rows != null ? rows : List.of()));
    }

    private void clearDetails() {
        if (detailsTable == null) return;
        detailsTable.getColumns().clear();
        detailsTable.setItems(FXCollections.observableArrayList());
    }

    private List<String[]> buildCsvRowsFromDetailsTable() {
        List<String[]> out = new ArrayList<>();
        if (detailsTable == null) return out;

        List<TableColumn<Map<String, Object>, ?>> cols = detailsTable.getColumns();
        String[] header = cols.stream().map(c -> c.getText() != null ? c.getText() : "").toArray(String[]::new);
        out.add(header);

        for (Map<String, Object> row : detailsTable.getItems()) {
            String[] line = new String[cols.size()];
            for (int i = 0; i < cols.size(); i++) {
                @SuppressWarnings("unchecked")
                TableColumn<Map<String, Object>, Object> col = (TableColumn<Map<String, Object>, Object>) cols.get(i);
                Object v;
                try {
                    v = col.getCellObservableValue(row) != null ? col.getCellObservableValue(row).getValue() : null;
                } catch (Exception ex) {
                    v = null;
                }
                line[i] = v != null ? String.valueOf(v) : "";
            }
            out.add(line);
        }
        return out;
    }

    private void setLoading(boolean loading, String message) {
        if (loadingOverlay != null) {
            loadingOverlay.setVisible(loading);
            loadingOverlay.setManaged(loading);
        }
        if (loadingIndicator != null) {
            loadingIndicator.setVisible(loading);
            loadingIndicator.setManaged(loading);
        }
        if (loadingLabel != null) {
            loadingLabel.setText(message != null ? message : "Loading...");
        }
    }

    private void setEmptyState(boolean show, String message) {
        if (emptyLabel == null) return;
        emptyLabel.setVisible(show);
        emptyLabel.setManaged(show);
        if (message != null && !message.isBlank()) {
            emptyLabel.setText(message);
        }
    }

    private void setChartVisible(Node n, boolean visible) {
        if (n == null) return;
        n.setVisible(visible);
        n.setManaged(visible);
    }

    private String safe(String s) {
        return s != null ? s : "";
    }
}


