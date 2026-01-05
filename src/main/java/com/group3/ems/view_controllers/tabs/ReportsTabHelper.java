package com.group3.ems.view_controllers.tabs;

/**
 * @author group3
 */

import com.group3.ems.controllers.EventAdminController;
import com.group3.ems.utils.CsvExportUtil;
import com.group3.ems.view_models.EventViewModel;
import com.group3.ems.view_models.ReportRowViewModel;
import javafx.collections.FXCollections;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ReportsTabHelper {

    private final EventAdminController controller;

    private final ComboBox<String> reportTypeComboBox;
    private final ComboBox<EventViewModel> eventFilterForReportsComboBox;
    private final DatePicker reportDateFromPicker;
    private final DatePicker reportDateToPicker;
    private final Label reportSummaryLabel1;
    private final Label reportSummaryLabel2;
    private final Label reportSummaryLabel3;
    private final TableView<ReportRowViewModel> reportTableView;
    private final TableColumn<ReportRowViewModel, String> reportCol1;
    private final TableColumn<ReportRowViewModel, String> reportCol2;
    private final TableColumn<ReportRowViewModel, String> reportCol3;

    private final Runnable reloadAllEventCombos;
    private final Runnable switchToEventsTab;
    private final Runnable switchToSessionsTab;
    private final Runnable switchToTicketsTab;

    private String currentReportType;

    public ReportsTabHelper(EventAdminController controller,
                            ComboBox<String> reportTypeComboBox,
                            ComboBox<EventViewModel> eventFilterForReportsComboBox,
                            DatePicker reportDateFromPicker,
                            DatePicker reportDateToPicker,
                            Label reportSummaryLabel1,
                            Label reportSummaryLabel2,
                            Label reportSummaryLabel3,
                            TableView<ReportRowViewModel> reportTableView,
                            TableColumn<ReportRowViewModel, String> reportCol1,
                            TableColumn<ReportRowViewModel, String> reportCol2,
                            TableColumn<ReportRowViewModel, String> reportCol3,
                            Runnable reloadAllEventCombos,
                            Runnable switchToEventsTab,
                            Runnable switchToSessionsTab,
                            Runnable switchToTicketsTab) {
        this.controller = Objects.requireNonNull(controller);
        this.reportTypeComboBox = reportTypeComboBox;
        this.eventFilterForReportsComboBox = eventFilterForReportsComboBox;
        this.reportDateFromPicker = reportDateFromPicker;
        this.reportDateToPicker = reportDateToPicker;
        this.reportSummaryLabel1 = reportSummaryLabel1;
        this.reportSummaryLabel2 = reportSummaryLabel2;
        this.reportSummaryLabel3 = reportSummaryLabel3;
        this.reportTableView = reportTableView;
        this.reportCol1 = reportCol1;
        this.reportCol2 = reportCol2;
        this.reportCol3 = reportCol3;
        this.reloadAllEventCombos = reloadAllEventCombos;
        this.switchToEventsTab = switchToEventsTab;
        this.switchToSessionsTab = switchToSessionsTab;
        this.switchToTicketsTab = switchToTicketsTab;
    }

    public void init() {
        if (reportTypeComboBox != null) {
            reportTypeComboBox.setItems(FXCollections.observableArrayList(
                    "Event Attendance",
                    "Session Occupancy",
                    "Ticket Usage",
                    "Registration Trends",
                    "Event Type Summary"
            ));
            reportTypeComboBox.getSelectionModel().selectFirst();
        }

        configureEventCombo(eventFilterForReportsComboBox);

        if (reportCol1 != null) reportCol1.setCellValueFactory(c -> c.getValue().column1Property());
        if (reportCol2 != null) reportCol2.setCellValueFactory(c -> c.getValue().column2Property());
        if (reportCol3 != null) reportCol3.setCellValueFactory(c -> c.getValue().column3Property());

        // Setup double-click drill-down
        if (reportTableView != null) {
            reportTableView.setRowFactory(tv -> {
                javafx.scene.control.TableRow<ReportRowViewModel> row = new javafx.scene.control.TableRow<>();
                row.setOnMouseClicked(event -> {
                    if (event.getClickCount() == 2 && !row.isEmpty()) {
                        handleRowDoubleClick(row.getItem());
                    }
                });
                return row;
            });
        }

        // Hide summary labels initially
        updateSummaryLabels("", "", "");
    }

    public void onGenerateReportClicked() {
        if (reportTypeComboBox == null || reportTableView == null) return;
        String type = reportTypeComboBox.getSelectionModel().getSelectedItem();
        if (type == null) return;

        currentReportType = type;
        EventViewModel ev = eventFilterForReportsComboBox != null ? eventFilterForReportsComboBox.getSelectionModel().getSelectedItem() : null;
        Long eventId = ev != null ? ev.getId() : null;
        var rows = controller.generateReport(type, eventId,
                reportDateFromPicker != null ? reportDateFromPicker.getValue() : null,
                reportDateToPicker != null ? reportDateToPicker.getValue() : null);

        List<ReportRowViewModel> viewModels = rows.stream()
                .map(r -> new ReportRowViewModel(r.column1(), r.column2(), r.column3()))
                .toList();
        reportTableView.setItems(FXCollections.observableArrayList(viewModels));

        // Update summary labels
        updateSummaryForReport(type, viewModels);
    }

    public void onClearReportFiltersClicked() {
        if (eventFilterForReportsComboBox != null) {
            eventFilterForReportsComboBox.getSelectionModel().clearSelection();
        }
        if (reportDateFromPicker != null) {
            reportDateFromPicker.setValue(null);
        }
        if (reportDateToPicker != null) {
            reportDateToPicker.setValue(null);
        }
    }

    public void onThisWeekClicked() {
        LocalDate now = LocalDate.now();
        LocalDate startOfWeek = now.minusDays(now.getDayOfWeek().getValue() - 1);
        if (reportDateFromPicker != null) {
            reportDateFromPicker.setValue(startOfWeek);
        }
        if (reportDateToPicker != null) {
            reportDateToPicker.setValue(now);
        }
    }

    public void onThisMonthClicked() {
        LocalDate now = LocalDate.now();
        LocalDate startOfMonth = now.withDayOfMonth(1);
        if (reportDateFromPicker != null) {
            reportDateFromPicker.setValue(startOfMonth);
        }
        if (reportDateToPicker != null) {
            reportDateToPicker.setValue(now);
        }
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

        String reportType = currentReportType != null ? currentReportType.toLowerCase().replace(" ", "_") : "report";
        String timestamp = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String eventSuffix = "";
        if (eventFilterForReportsComboBox != null && eventFilterForReportsComboBox.getSelectionModel().getSelectedItem() != null) {
            Long eventId = eventFilterForReportsComboBox.getSelectionModel().getSelectedItem().getId();
            eventSuffix = "_event_" + eventId;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export report to CSV");
        chooser.setInitialFileName(reportType + eventSuffix + "_" + timestamp + ".csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        java.io.File file = chooser.showSaveDialog(reportTableView.getScene().getWindow());
        if (file == null) return;

        try {
            List<String[]> data = new ArrayList<>();
            // Add appropriate headers based on report type
            String[] headers = getCsvHeadersForReportType(currentReportType);
            data.add(headers);
            for (ReportRowViewModel r : reportTableView.getItems()) {
                data.add(new String[]{
                    r.getColumn1() != null ? r.getColumn1() : "",
                    r.getColumn2() != null ? r.getColumn2() : "",
                    r.getColumn3() != null ? r.getColumn3() : ""
                });
            }
            Path filePath = Path.of(file.toURI());
            CsvExportUtil.writeCsv(filePath, data);
            new Alert(Alert.AlertType.INFORMATION, 
                    "Report exported successfully to:\n" + filePath.toAbsolutePath()).showAndWait();
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Export failed: " + e.getMessage()).showAndWait();
        }
    }

    private void updateSummaryForReport(String reportType, List<ReportRowViewModel> rows) {
        if (rows == null || rows.isEmpty()) {
            updateSummaryLabels("", "", "");
            return;
        }

        switch (reportType) {
            case "Event Attendance":
                long totalEvents = rows.stream()
                        .filter(r -> r.getColumn1() != null && !r.getColumn1().equals("No data"))
                        .count();
                long totalAttendees = rows.stream()
                        .filter(r -> r.getColumn2() != null && !r.getColumn2().isEmpty())
                        .mapToLong(r -> {
                            try {
                                return Long.parseLong(r.getColumn2());
                            } catch (NumberFormatException e) {
                                return 0;
                            }
                        })
                        .sum();
                updateSummaryLabels(
                        "Total Events: " + totalEvents,
                        "Total Unique Attendees: " + totalAttendees,
                        ""
                );
                break;

            case "Session Occupancy":
                long totalSessions = rows.stream()
                        .filter(r -> r.getColumn1() != null && !r.getColumn1().equals("No data") && !r.getColumn1().equals("Select an event"))
                        .count();
                double avgOccupancy = rows.stream()
                        .filter(r -> r.getColumn2() != null && r.getColumn2().contains("/"))
                        .mapToDouble(r -> {
                            try {
                                String[] parts = r.getColumn2().split("/");
                                if (parts.length == 2) {
                                    int registered = Integer.parseInt(parts[0].trim());
                                    int capacity = Integer.parseInt(parts[1].trim());
                                    return capacity > 0 ? (double) registered / capacity * 100.0 : 0.0;
                                }
                            } catch (Exception e) {
                                // ignore
                            }
                            return 0.0;
                        })
                        .average()
                        .orElse(0.0);
                updateSummaryLabels(
                        "Average Occupancy: " + String.format("%.2f%%", avgOccupancy),
                        "Total Sessions: " + totalSessions,
                        ""
                );
                break;

            case "Ticket Usage":
                long totalTickets = rows.stream()
                        .filter(r -> r.getColumn2() != null && !r.getColumn2().isEmpty())
                        .mapToLong(r -> {
                            try {
                                return Long.parseLong(r.getColumn2());
                            } catch (NumberFormatException e) {
                                return 0;
                            }
                        })
                        .sum();
                StringBuilder statusSummary = new StringBuilder();
                for (ReportRowViewModel row : rows) {
                    if (row.getColumn1() != null && row.getColumn2() != null) {
                        statusSummary.append(row.getColumn1()).append(": ").append(row.getColumn2()).append("  ");
                    }
                }
                updateSummaryLabels(
                        "Total Tickets: " + totalTickets,
                        statusSummary.toString().trim(),
                        ""
                );
                break;

            case "Registration Trends":
                long totalRegistrations = rows.stream()
                        .filter(r -> r.getColumn2() != null && !r.getColumn2().isEmpty())
                        .mapToLong(r -> {
                            try {
                                return Long.parseLong(r.getColumn2());
                            } catch (NumberFormatException e) {
                                return 0;
                            }
                        })
                        .sum();
                String firstDate = rows.stream()
                        .filter(r -> r.getColumn1() != null && !r.getColumn1().isEmpty() && !r.getColumn1().equals("No data"))
                        .map(ReportRowViewModel::getColumn1)
                        .findFirst()
                        .orElse("");
                String lastDate = rows.stream()
                        .filter(r -> r.getColumn1() != null && !r.getColumn1().isEmpty() && !r.getColumn1().equals("No data"))
                        .map(ReportRowViewModel::getColumn1)
                        .reduce((first, second) -> second)
                        .orElse("");
                updateSummaryLabels(
                        "Total Registrations: " + totalRegistrations,
                        firstDate.isEmpty() ? "" : "Period: " + firstDate + " → " + lastDate,
                        ""
                );
                break;

            case "Event Type Summary":
                long eventTypeCount = rows.stream()
                        .filter(r -> r.getColumn1() != null && !r.getColumn1().equals("No data"))
                        .count();
                String topEventType = rows.stream()
                        .filter(r -> r.getColumn2() != null && r.getColumn2().contains("Registrations:"))
                        .max((r1, r2) -> {
                            try {
                                String reg1 = r1.getColumn2().split("Registrations:")[1].trim().split(",")[0];
                                String reg2 = r2.getColumn2().split("Registrations:")[1].trim().split(",")[0];
                                return Long.compare(Long.parseLong(reg1), Long.parseLong(reg2));
                            } catch (Exception e) {
                                return 0;
                            }
                        })
                        .map(r -> r.getColumn1() != null ? r.getColumn1() : "")
                        .orElse("N/A");
                updateSummaryLabels(
                        "Number of Event Types: " + eventTypeCount,
                        "Top Event Type by Registrations: " + topEventType,
                        ""
                );
                break;

            default:
                updateSummaryLabels("", "", "");
        }
    }

    private void updateSummaryLabels(String label1, String label2, String label3) {
        if (reportSummaryLabel1 != null) {
            reportSummaryLabel1.setText(label1 != null ? label1 : "");
            reportSummaryLabel1.setVisible(label1 != null && !label1.isEmpty());
        }
        if (reportSummaryLabel2 != null) {
            reportSummaryLabel2.setText(label2 != null ? label2 : "");
            reportSummaryLabel2.setVisible(label2 != null && !label2.isEmpty());
        }
        if (reportSummaryLabel3 != null) {
            reportSummaryLabel3.setText(label3 != null ? label3 : "");
            reportSummaryLabel3.setVisible(label3 != null && !label3.isEmpty());
        }
    }

    private void handleRowDoubleClick(ReportRowViewModel row) {
        if (row == null || currentReportType == null) return;

        try {
            switch (currentReportType) {
                case "Event Attendance":
                    // Extract event name from column1, switch to Events tab
                    if (row.getColumn1() != null && !row.getColumn1().equals("No data")) {
                        if (switchToEventsTab != null) {
                            switchToEventsTab.run();
                        }
                    }
                    break;

                case "Session Occupancy":
                    // Extract session title from column1, find session, switch to Sessions tab
                    if (row.getColumn1() != null && !row.getColumn1().equals("No data") && !row.getColumn1().equals("Select an event")) {
                        if (switchToSessionsTab != null) {
                            switchToSessionsTab.run();
                        }
                    }
                    break;

                case "Ticket Usage":
                    // Switch to Tickets tab with status filter
                    if (row.getColumn1() != null && !row.getColumn1().equals("No data")) {
                        if (switchToTicketsTab != null) {
                            switchToTicketsTab.run();
                        }
                    }
                    break;

                default:
                    // No drill-down for other report types
                    break;
            }
        } catch (Exception e) {
            // Silently fail - drill-down is optional
        }
    }

    private String[] getCsvHeadersForReportType(String reportType) {
        if (reportType == null) {
            return new String[]{"Column 1", "Column 2", "Column 3"};
        }
        switch (reportType) {
            case "Event Attendance":
                return new String[]{"Event Name", "Attendee Count", "Date Range"};
            case "Session Occupancy":
                return new String[]{"Session Title", "Registered / Capacity", "Available"};
            case "Ticket Usage":
                return new String[]{"Status", "Count", ""};
            case "Registration Trends":
                return new String[]{"Date", "Registrations Count", "Attendees / Events"};
            case "Event Type Summary":
                return new String[]{"Event Type", "Event Count / Registrations", "Avg Occupancy %"};
            default:
                return new String[]{"Column 1", "Column 2", "Column 3"};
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
