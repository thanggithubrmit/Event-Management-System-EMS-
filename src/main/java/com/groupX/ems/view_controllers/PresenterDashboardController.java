package com.groupX.ems.view_controllers;

import com.groupX.ems.controllers.PresenterController;
import com.groupX.ems.utils.CsvExportUtil;
import com.groupX.ems.utils.LocalStorageUtil;
import com.groupX.ems.view_models.SessionViewModel;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PresenterDashboardController {

    @FXML
    private Label welcomeLabel;
    @FXML
    private NavbarController navbarController;

    // --- SESSIONS TAB ---
    @FXML
    private TextField searchSessionField;
    @FXML
    private TableView<SessionViewModel> sessionsTable;
    @FXML
    private TableColumn<SessionViewModel, String> colSessionTitle;
    @FXML
    private TableColumn<SessionViewModel, String> colSessionEvent;
    @FXML
    private TableColumn<SessionViewModel, String> colSessionTime;
    @FXML
    private TableColumn<SessionViewModel, String> colSessionVenue;
    @FXML
    private TableColumn<SessionViewModel, Number> colAudienceSize;

    // Data lists for filtering
    private final ObservableList<SessionViewModel> masterSessionData = FXCollections.observableArrayList();
    private FilteredList<SessionViewModel> filteredSessionData;

    // --- STATISTICS TAB ---
    @FXML
    private Label totalSessionsLabel;
    @FXML
    private Label totalAudienceLabel;
    @FXML
    private PieChart eventTypePieChart;
    @FXML
    private LineChart<String, Number> engagementLineChart;

    private PresenterController presenterController;
    private long currentUserId;

    public void setPresenterController(PresenterController presenterController) {
        this.presenterController = presenterController;
    }

    @FXML
    public void initialize() {
        if (navbarController != null)
            navbarController.refreshUserState();

        setupTable();

        var user = LocalStorageUtil.loadCurrentUser();
        if (user.isPresent()) {
            this.currentUserId = user.get().personId();
            welcomeLabel.setText("Welcome Presenter, " + user.get().username());
        }

        filteredSessionData = new FilteredList<>(masterSessionData, p -> true);

        if (searchSessionField != null) {
            searchSessionField.textProperty().addListener((observable, oldValue, newValue) -> {
                filteredSessionData.setPredicate(session -> {
                    if (newValue == null || newValue.isEmpty()) {
                        return true;
                    }
                    String lowerCaseFilter = newValue.toLowerCase();

                    if (session.getTitle().toLowerCase().contains(lowerCaseFilter)) {
                        return true;
                    } else if (session.getEventName() != null
                            && session.getEventName().toLowerCase().contains(lowerCaseFilter)) {
                        return true;
                    } else if (session.getVenue() != null
                            && session.getVenue().toLowerCase().contains(lowerCaseFilter)) {
                        return true;
                    }
                    return false;
                });
            });
        }

        SortedList<SessionViewModel> sortedData = new SortedList<>(filteredSessionData);
        sortedData.comparatorProperty().bind(sessionsTable.comparatorProperty());
        sessionsTable.setItems(sortedData);

        loadData();

    }

    private void setupTable() {
        colSessionTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        colSessionEvent.setCellValueFactory(new PropertyValueFactory<>("eventName"));
        colSessionTime.setCellValueFactory(new PropertyValueFactory<>("timeRangeText"));
        colSessionVenue.setCellValueFactory(new PropertyValueFactory<>("venue"));
        colAudienceSize.setCellValueFactory(new PropertyValueFactory<>("audienceCount"));
    }

    private void loadData() {
        if (presenterController == null || currentUserId == 0)
            return;

        List<SessionViewModel> sessions = presenterController.getAssignedSessions(currentUserId);

        Map<String, Integer> audienceStats = presenterController.getAudienceStats(currentUserId);
        int totalAudience = 0;

        for (SessionViewModel vm : sessions) {
            Integer count = audienceStats.getOrDefault(vm.getTitle(), 0);
            vm.setAudienceCount(count);
            totalAudience += count;
        }

        masterSessionData.setAll(sessions);

        if (totalSessionsLabel != null)
            totalSessionsLabel.setText(String.valueOf(sessions.size()));
        if (totalAudienceLabel != null)
            totalAudienceLabel.setText(String.valueOf(totalAudience));

        if (eventTypePieChart != null) {
            eventTypePieChart.getData().clear();
            Map<String, Integer> typeStats = presenterController.getEventTypeStats(currentUserId);
            typeStats.forEach((type, count) -> eventTypePieChart.getData().add(new PieChart.Data(type, count)));
        }

        if (engagementLineChart != null) {
            engagementLineChart.getData().clear();
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Attendance");

            Map<String, Integer> trends = presenterController.getEngagementTrends(currentUserId);
            trends.forEach((date, count) -> series.getData().add(new XYChart.Data<>(date, count)));

            engagementLineChart.getData().add(series);
        }
    }

    @FXML
    private void handleUploadMaterial() {
        SessionViewModel selected = sessionsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Select a session to upload materials for.");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Upload Session Material");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Documents", "*.pdf", "*.ppt", "*.pptx"));
        File file = fileChooser.showOpenDialog(sessionsTable.getScene().getWindow());

        if (file != null) {
            try {
                presenterController.uploadMaterial(selected.getId(), currentUserId, file);
                showAlert(Alert.AlertType.INFORMATION, "Success", "Material uploaded successfully!");
            } catch (Exception e) {
                showAlert(Alert.AlertType.ERROR, "Upload Failed", e.getMessage());
            }
        }
    }

    @FXML
    private void handleExportSummary() {
        if (sessionsTable.getItems().isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "No Data", "Nothing to export.");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Activity Summary");
        fileChooser.setInitialFileName("presenter_summary.csv");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File file = fileChooser.showSaveDialog(sessionsTable.getScene().getWindow());

        if (file != null) {
            try {
                List<String[]> rows = new ArrayList<>();
                rows.add(new String[] { "Session Title", "Event", "Venue", "Time", "Audience Size" });

                for (SessionViewModel s : sessionsTable.getItems()) {
                    rows.add(new String[] {
                            s.getTitle(),
                            s.getEventName(),
                            s.getVenue(),
                            s.getTimeRangeText(),
                            String.valueOf(s.getAudienceCount())
                    });
                }

                CsvExportUtil.writeCsv(file.toPath(), rows);
                showAlert(Alert.AlertType.INFORMATION, "Success", "Summary exported successfully!");
            } catch (Exception e) {
                showAlert(Alert.AlertType.ERROR, "Export Failed", e.getMessage());
            }
        }
    }

    @FXML
    private void handleRefresh() {
        loadData();
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
