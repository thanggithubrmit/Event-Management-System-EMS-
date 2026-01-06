package com.group3.ems.view_controllers.eventadmin;

/**
 * @author group3
 */

import com.group3.ems.controllers.EventAdminController;
import com.group3.ems.utils.CsvExportUtil;
import com.group3.ems.view_models.EventViewModel;
import com.group3.ems.view_models.reports.EventAdminMvpReportData;
import com.group3.ems.view_models.reports.EventAttendanceRow;
import com.group3.ems.view_models.reports.RegistrationTrendPoint;
import com.group3.ems.view_models.reports.TicketStatusRow;
import com.group3.ems.view_models.reports.TicketTypeRow;
import com.group3.ems.view_models.reports.TicketUsageReport;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TabPane;
import javafx.scene.control.Tooltip;
import javafx.stage.FileChooser;

import java.nio.file.Path;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class EventAdminReportsTabHelper {

    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DecimalFormat PCT_FMT = new DecimalFormat("0.00");

    private final EventAdminController controller;

    private final DatePicker fromDatePicker;
    private final DatePicker toDatePicker;
    private final ComboBox<EventViewModel> eventFilterComboBox;
    private final Button applyButton;
    private final Button clearButton;
    private final Button refreshButton;
    private final Button exportCsvButton;
    private final ProgressIndicator loadingIndicator;

    private final Label totalAttendanceValueLabel;
    private final Label avgOccupancyValueLabel;
    private final Label totalTicketsValueLabel;
    private final Label peakDayValueLabel;

    private final TabPane chartsTabPane;
    private final BarChart<String, Number> attendanceBarChart;
    private final PieChart ticketStatusPieChart;
    private final BarChart<String, Number> ticketTypeBarChart;
    private final LineChart<String, Number> registrationsLineChart;

    private boolean isLoaded = false;
    private EventAdminMvpReportData currentData;

    private LocalDate lastFrom;
    private LocalDate lastTo;
    private Long lastEventId;

    public EventAdminReportsTabHelper(EventAdminController controller,
                                     DatePicker fromDatePicker,
                                     DatePicker toDatePicker,
                                     ComboBox<EventViewModel> eventFilterComboBox,
                                     Button applyButton,
                                     Button clearButton,
                                     Button refreshButton,
                                     Button exportCsvButton,
                                     ProgressIndicator loadingIndicator,
                                     Label totalAttendanceValueLabel,
                                     Label avgOccupancyValueLabel,
                                     Label totalTicketsValueLabel,
                                     Label peakDayValueLabel,
                                     TabPane chartsTabPane,
                                     BarChart<String, Number> attendanceBarChart,
                                     PieChart ticketStatusPieChart,
                                     BarChart<String, Number> ticketTypeBarChart,
                                     LineChart<String, Number> registrationsLineChart) {
        this.controller = Objects.requireNonNull(controller);
        this.fromDatePicker = fromDatePicker;
        this.toDatePicker = toDatePicker;
        this.eventFilterComboBox = eventFilterComboBox;
        this.applyButton = applyButton;
        this.clearButton = clearButton;
        this.refreshButton = refreshButton;
        this.exportCsvButton = exportCsvButton;
        this.loadingIndicator = loadingIndicator;
        this.totalAttendanceValueLabel = totalAttendanceValueLabel;
        this.avgOccupancyValueLabel = avgOccupancyValueLabel;
        this.totalTicketsValueLabel = totalTicketsValueLabel;
        this.peakDayValueLabel = peakDayValueLabel;
        this.chartsTabPane = chartsTabPane;
        this.attendanceBarChart = attendanceBarChart;
        this.ticketStatusPieChart = ticketStatusPieChart;
        this.ticketTypeBarChart = ticketTypeBarChart;
        this.registrationsLineChart = registrationsLineChart;
    }

    public void init() {
        if (loadingIndicator != null) {
            loadingIndicator.setVisible(false);
            loadingIndicator.setManaged(false);
        }

        // Default range = last 30 days
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(29);
        if (fromDatePicker != null && fromDatePicker.getValue() == null) fromDatePicker.setValue(start);
        if (toDatePicker != null && toDatePicker.getValue() == null) toDatePicker.setValue(end);

        if (applyButton != null) applyButton.setOnAction(e -> onApply());
        if (clearButton != null) clearButton.setOnAction(e -> onClear());
        if (refreshButton != null) refreshButton.setOnAction(e -> refreshAsync());
        if (exportCsvButton != null) exportCsvButton.setOnAction(e -> onExportCsv());

        // Axis labels (nice defaults)
        if (attendanceBarChart != null && attendanceBarChart.getYAxis() instanceof javafx.scene.chart.NumberAxis y) {
            y.setLabel("Active Registrations");
        }
        if (ticketTypeBarChart != null && ticketTypeBarChart.getYAxis() instanceof javafx.scene.chart.NumberAxis y) {
            y.setLabel("Tickets");
        }
    }

    public boolean isLoaded() {
        return isLoaded;
    }

    public void refreshAsync() {
        // Re-run last filter if exists, else use current controls
        LocalDate from = lastFrom != null ? lastFrom : (fromDatePicker != null ? fromDatePicker.getValue() : null);
        LocalDate to = lastTo != null ? lastTo : (toDatePicker != null ? toDatePicker.getValue() : null);
        Long eventId = lastEventId != null ? lastEventId : getSelectedEventIdOrNull();
        loadAsync(from, to, eventId);
    }

    public void onApply() {
        LocalDate from = fromDatePicker != null ? fromDatePicker.getValue() : null;
        LocalDate to = toDatePicker != null ? toDatePicker.getValue() : null;
        Long eventId = getSelectedEventIdOrNull();
        loadAsync(from, to, eventId);
    }

    public void onClear() {
        if (eventFilterComboBox != null) eventFilterComboBox.getSelectionModel().clearSelection();
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(29);
        if (fromDatePicker != null) fromDatePicker.setValue(start);
        if (toDatePicker != null) toDatePicker.setValue(end);

        lastFrom = null;
        lastTo = null;
        lastEventId = null;
        loadAsync(start, end, null);
    }

    private Long getSelectedEventIdOrNull() {
        if (eventFilterComboBox == null) return null;
        EventViewModel ev = eventFilterComboBox.getSelectionModel().getSelectedItem();
        if (ev == null) return null;
        long id = ev.getId();
        return id > 0 ? id : null;
    }

    private void loadAsync(LocalDate from, LocalDate to, Long eventId) {
        // Normalize range in helper to avoid obvious UX mistakes
        LocalDate end = to != null ? to : LocalDate.now();
        LocalDate start = from != null ? from : end.minusDays(29);
        if (start.isAfter(end)) {
            LocalDate tmp = start;
            start = end;
            end = tmp;
        }

        final LocalDate startFinal = start;
        final LocalDate endFinal = end;

        lastFrom = startFinal;
        lastTo = endFinal;
        lastEventId = eventId;

        setLoading(true);

        Task<EventAdminMvpReportData> task = new Task<>() {
            @Override
            protected EventAdminMvpReportData call() {
                return controller.buildMvpReportData(startFinal, endFinal, eventId);
            }

            @Override
            protected void succeeded() {
                EventAdminMvpReportData data = getValue();
                Platform.runLater(() -> {
                    setLoading(false);
                    currentData = data;
                    updateMetricCards(data);
                    updateAttendanceChart(data.attendance());
                    updateTicketUsageCharts(data.ticketUsage());
                    updateTrendsChart(data.trends());
                    isLoaded = true;
                });
            }

            @Override
            protected void failed() {
                Platform.runLater(() -> {
                    setLoading(false);
                    Throwable ex = getException();
                    new Alert(Alert.AlertType.ERROR, "Failed to load reports: " + (ex != null ? ex.getMessage() : "Unknown error")).showAndWait();
                });
            }
        };

        new Thread(task).start();
    }

    private void setLoading(boolean loading) {
        if (loadingIndicator == null) return;
        loadingIndicator.setManaged(loading);
        loadingIndicator.setVisible(loading);
    }

    private void updateMetricCards(EventAdminMvpReportData data) {
        if (data == null) return;
        if (totalAttendanceValueLabel != null) totalAttendanceValueLabel.setText(String.valueOf(data.totalActiveRegistrations()));
        if (avgOccupancyValueLabel != null) avgOccupancyValueLabel.setText(PCT_FMT.format(data.averageOccupancyPercent()) + "%");
        if (totalTicketsValueLabel != null && data.ticketUsage() != null) totalTicketsValueLabel.setText(String.valueOf(data.ticketUsage().totalTickets()));
        if (peakDayValueLabel != null) {
            if (data.peakRegistrationDay() != null) {
                peakDayValueLabel.setText(DAY_FMT.format(data.peakRegistrationDay()) + " (" + data.peakRegistrationCount() + ")");
            } else {
                peakDayValueLabel.setText("N/A");
            }
        }
    }

    private void updateAttendanceChart(List<EventAttendanceRow> rows) {
        if (attendanceBarChart == null) return;
        attendanceBarChart.getData().clear();

        List<EventAttendanceRow> sorted = rows != null ? new ArrayList<>(rows) : new ArrayList<>();
        sorted.sort(Comparator.comparingLong(EventAttendanceRow::attendeeCount).reversed());

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        List<String> categories = new ArrayList<>();
        for (EventAttendanceRow r : sorted) {
            String name = r.eventName() != null && !r.eventName().isBlank() ? r.eventName() : ("Event #" + r.eventId());
            XYChart.Data<String, Number> d = new XYChart.Data<>(name, r.attendeeCount());
            series.getData().add(d);
            categories.add(name);
        }
        attendanceBarChart.getData().add(series);

        // Tooltips (need nodes created after chart renders)
        Platform.runLater(() -> {
            configureCategoryAxis(attendanceBarChart, categories, 45);
            forceChartLayout(attendanceBarChart);
            for (int idx = 0; idx < sorted.size(); idx++) {
                EventAttendanceRow r = sorted.get(idx);
                XYChart.Data<String, Number> d = series.getData().get(idx);
                if (d.getNode() != null) {
                    Tooltip.install(d.getNode(), new Tooltip(
                            (r.eventName() != null ? r.eventName() : "Event #" + r.eventId())
                                    + "\nActive registrations: " + r.attendeeCount()
                                    + "\nOccupancy: " + PCT_FMT.format(r.occupancyPercent()) + "%"
                    ));
                }
            }
        });
    }

    private void updateTicketUsageCharts(TicketUsageReport usage) {
        if (usage == null) return;

        if (ticketStatusPieChart != null) {
            ticketStatusPieChart.getData().clear();
            long total = Math.max(0, usage.totalTickets());
            for (TicketStatusRow r : usage.byStatus()) {
                PieChart.Data slice = new PieChart.Data(r.status(), r.count());
                ticketStatusPieChart.getData().add(slice);
            }
            Platform.runLater(() -> {
                for (PieChart.Data slice : ticketStatusPieChart.getData()) {
                    double pct = total > 0 ? (slice.getPieValue() / (double) total) * 100.0 : 0.0;
                    if (slice.getNode() != null) {
                        Tooltip.install(slice.getNode(), new Tooltip(slice.getName() + ": " + (long) slice.getPieValue() + " (" + PCT_FMT.format(pct) + "%)"));
                    }
                }
            });
        }

        if (ticketTypeBarChart != null) {
            ticketTypeBarChart.getData().clear();
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            List<String> categories = new ArrayList<>();
            for (TicketTypeRow r : usage.byType()) {
                XYChart.Data<String, Number> d = new XYChart.Data<>(r.type(), r.count());
                series.getData().add(d);
                categories.add(r.type());
            }
            ticketTypeBarChart.getData().add(series);
            long total = Math.max(0, usage.totalTickets());
            Platform.runLater(() -> {
                configureCategoryAxis(ticketTypeBarChart, categories, 0);
                forceChartLayout(ticketTypeBarChart);
                for (XYChart.Data<String, Number> d : series.getData()) {
                    if (d.getNode() != null) {
                        double pct = total > 0 ? (d.getYValue().doubleValue() / (double) total) * 100.0 : 0.0;
                        Tooltip.install(d.getNode(), new Tooltip(d.getXValue() + ": " + d.getYValue().longValue() + " (" + PCT_FMT.format(pct) + "%)"));
                    }
                }
            });
        }
    }

    private void updateTrendsChart(List<RegistrationTrendPoint> points) {
        if (registrationsLineChart == null) return;
        registrationsLineChart.getData().clear();

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        List<RegistrationTrendPoint> safe = points != null ? points : List.of();
        List<String> categories = new ArrayList<>();
        for (RegistrationTrendPoint p : safe) {
            String day = p.day() != null ? DAY_FMT.format(p.day()) : "";
            series.getData().add(new XYChart.Data<>(day, p.registrations()));
            categories.add(day);
        }
        registrationsLineChart.getData().add(series);

        Platform.runLater(() -> {
            // Trend charts often have many dates; slight rotation helps avoid label pile-up.
            configureCategoryAxis(registrationsLineChart, categories, 45);
            forceChartLayout(registrationsLineChart);
        });
    }

    private void configureCategoryAxis(XYChart<?, ?> chart, List<String> categories, double rotationDegrees) {
        if (chart == null || chart.getXAxis() == null) return;
        if (!(chart.getXAxis() instanceof CategoryAxis axis)) return;
        axis.setAutoRanging(false);
        axis.setCategories(FXCollections.observableArrayList(categories != null ? categories : List.of()));
        axis.setTickLabelRotation(rotationDegrees);
        axis.setTickLabelGap(4);
    }

    /**
     * JavaFX charts inside TabPane sometimes need an explicit CSS/layout pass after data changes,
     * otherwise tick labels can appear \"stuck\" until the next UI interaction (e.g. Refresh / resize).
     */
    private void forceChartLayout(javafx.scene.chart.Chart chart) {
        if (chart == null) return;
        // Only do this once the chart is attached to a Scene
        if (chart.getScene() == null) {
            Platform.runLater(() -> forceChartLayout(chart));
            return;
        }
        chart.applyCss();
        chart.layout();
    }

    public void onExportCsv() {
        if (currentData == null || chartsTabPane == null) {
            new Alert(Alert.AlertType.INFORMATION, "No report data to export yet.").showAndWait();
            return;
        }

        int tabIdx = chartsTabPane.getSelectionModel().getSelectedIndex();
        String tabName = chartsTabPane.getSelectionModel().getSelectedItem() != null
                ? chartsTabPane.getSelectionModel().getSelectedItem().getText()
                : "report";

        String timestamp = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export " + tabName + " to CSV");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));

        String baseName = tabName.toLowerCase().replace(" ", "_");
        chooser.setInitialFileName(baseName + "_" + timestamp + ".csv");
        java.io.File file = chooser.showSaveDialog(chartsTabPane.getScene().getWindow());
        if (file == null) return;
        Path path = Path.of(file.toURI());

        try {
            List<String[]> rows = new ArrayList<>();
            if (tabIdx == 0) {
                // Attendance
                rows.add(new String[]{"eventId", "eventName", "activeRegistrations", "capacityTotal", "occupancyPercent"});
                for (EventAttendanceRow r : currentData.attendance()) {
                    rows.add(new String[]{
                            String.valueOf(r.eventId()),
                            r.eventName() != null ? r.eventName() : "",
                            String.valueOf(r.attendeeCount()),
                            String.valueOf(r.capacityTotal()),
                            PCT_FMT.format(r.occupancyPercent())
                    });
                }
            } else if (tabIdx == 1) {
                // Ticket usage (two sections)
                rows.add(new String[]{"[Ticket Status]"});
                rows.add(new String[]{"status", "count"});
                for (TicketStatusRow r : currentData.ticketUsage().byStatus()) {
                    rows.add(new String[]{r.status(), String.valueOf(r.count())});
                }
                rows.add(new String[]{}); // blank row
                rows.add(new String[]{"[Ticket Type]"});
                rows.add(new String[]{"type", "count"});
                for (TicketTypeRow r : currentData.ticketUsage().byType()) {
                    rows.add(new String[]{r.type(), String.valueOf(r.count())});
                }
            } else {
                // Trends
                rows.add(new String[]{"day", "registrations"});
                for (RegistrationTrendPoint p : currentData.trends()) {
                    rows.add(new String[]{
                            p.day() != null ? DAY_FMT.format(p.day()) : "",
                            String.valueOf(p.registrations())
                    });
                }
            }

            CsvExportUtil.writeCsv(path, rows);
            new Alert(Alert.AlertType.INFORMATION, "Exported successfully to:\n" + path.toAbsolutePath()).showAndWait();
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Export failed: " + e.getMessage()).showAndWait();
        }
    }
}


