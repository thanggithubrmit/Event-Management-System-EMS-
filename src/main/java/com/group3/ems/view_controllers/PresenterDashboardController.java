package com.group3.ems.view_controllers;

/**
 * @author group3
 */


import com.group3.ems.controllers.PresenterController;
import com.group3.ems.utils.CsvExportUtil;
import com.group3.ems.utils.LocalStorageUtil;
import com.group3.ems.view_models.SessionViewModel;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PresenterDashboardController {

    private static final Logger LOGGER = LoggerFactory.getLogger(PresenterDashboardController.class);

    @FXML
    private Label welcomeLabel;
    @FXML
    private NavbarController navbarController;
    @FXML
    private TabPane dashboardTabPane;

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
    private boolean sessionsTabLoaded = false;
    private boolean statisticsTabLoaded = false;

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

        // Setup tab selection listeners for lazy loading
        setupTabSelectionListeners();

        // Load "My Sessions" tab immediately (it's the default tab)
        if (dashboardTabPane != null && dashboardTabPane.getTabs().size() > 0) {
            Tab selectedTab = dashboardTabPane.getSelectionModel().getSelectedItem();
            if (selectedTab != null && "My Sessions".equals(selectedTab.getText())) {
                loadSessionsDataAsync();
            }
        }
        loadData();

    }

    private void setupTable() {
        colSessionTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        colSessionEvent.setCellValueFactory(new PropertyValueFactory<>("eventName"));
        colSessionTime.setCellValueFactory(new PropertyValueFactory<>("timeRangeText"));
        colSessionVenue.setCellValueFactory(new PropertyValueFactory<>("venue"));
        colAudienceSize.setCellValueFactory(new PropertyValueFactory<>("audienceCount"));
    }

    private void setupTabSelectionListeners() {
        if (dashboardTabPane == null)
            return;

        // My Sessions tab - load immediately if selected
        Tab sessionsTab = findTabByText("My Sessions");
        if (sessionsTab != null) {
            sessionsTab.selectedProperty().addListener((obs, wasSelected, isNowSelected) -> {
                if (isNowSelected && !sessionsTabLoaded) {
                    loadSessionsDataAsync();
                }
            });
        }

        // Statistics & Analytics tab - lazy load
        Tab statisticsTab = findTabByText("Statistics & Analytics");
        if (statisticsTab != null) {
            statisticsTab.selectedProperty().addListener((obs, wasSelected, isNowSelected) -> {
                if (isNowSelected && !statisticsTabLoaded) {
                    loadStatisticsDataAsync();
                }
            });
        }
    }

    private Tab findTabByText(String text) {
        if (dashboardTabPane == null)
            return null;
        return dashboardTabPane.getTabs().stream()
                .filter(tab -> text.equals(tab.getText()))
                .findFirst()
                .orElse(null);
    }

    private void loadSessionsDataAsync() {
        if (presenterController == null || currentUserId == 0)
            return;

        Task<List<SessionViewModel>> task = new Task<List<SessionViewModel>>() {
            @Override
            protected List<SessionViewModel> call() throws Exception {
                List<SessionViewModel> sessions = presenterController.getAssignedSessions(currentUserId);
                Map<String, Integer> audienceStats = presenterController.getAudienceStats(currentUserId);

                for (SessionViewModel vm : sessions) {
                    Integer count = audienceStats.getOrDefault(vm.getTitle(), 0);
                    vm.setAudienceCount(count);
                }

                return sessions;
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    masterSessionData.setAll(getValue());
                    sessionsTabLoaded = true;
                });
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to load sessions data", getException());
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR,
                            "Failed to load sessions data: " + getException().getMessage()).showAndWait();
                });
            }
        };
        new Thread(task).start();
    }

    private void loadStatisticsDataAsync() {
        if (presenterController == null || currentUserId == 0)
            return;

        Task<Void> task = new Task<Void>() {
            private List<SessionViewModel> sessions;
            private Map<String, Integer> audienceStats;
            private Map<String, Integer> typeStats;
            private Map<String, Integer> trends;
            private int totalAudience;

            @Override
            protected Void call() throws Exception {
                sessions = presenterController.getAssignedSessions(currentUserId);
                audienceStats = presenterController.getAudienceStats(currentUserId);
                typeStats = presenterController.getEventTypeStats(currentUserId);
                trends = presenterController.getEngagementTrends(currentUserId);

                totalAudience = 0;
                for (SessionViewModel vm : sessions) {
                    Integer count = audienceStats.getOrDefault(vm.getTitle(), 0);
                    totalAudience += count;
                }

                return null;
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    if (totalSessionsLabel != null)
                        totalSessionsLabel.setText(String.valueOf(sessions.size()));
                    if (totalAudienceLabel != null)
                        totalAudienceLabel.setText(String.valueOf(totalAudience));

                    if (eventTypePieChart != null) {
                        eventTypePieChart.getData().clear();
                        typeStats.forEach(
                                (type, count) -> eventTypePieChart.getData().add(new PieChart.Data(type, count)));
                    }

                    if (engagementLineChart != null) {
                        engagementLineChart.getData().clear();
                        XYChart.Series<String, Number> series = new XYChart.Series<>();
                        series.setName("Attendance");
                        trends.forEach((date, count) -> series.getData().add(new XYChart.Data<>(date, count)));
                        engagementLineChart.getData().add(series);
                    }

                    statisticsTabLoaded = true;
                });
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to load statistics data", getException());
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR,
                            "Failed to load statistics data: " + getException().getMessage()).showAndWait();
                });
            }
        };
        new Thread(task).start();
    }

    private void loadData() {
        loadSessionsDataAsync();
        loadStatisticsDataAsync();

    }

    public void refreshAsync() {
        loadSessionsDataAsync();
        loadStatisticsDataAsync();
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
        refreshAsync();
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
