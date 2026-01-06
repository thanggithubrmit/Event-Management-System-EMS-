package com.group3.ems.view_controllers.tabs;

/**
 * @author group3
 */

import com.group3.ems.controllers.EventAdminController;
import com.group3.ems.models.Person;
import com.group3.ems.models.Session;
import com.group3.ems.models.enums.SessionStatus;
import com.group3.ems.utils.LocalStorageUtil;
import com.group3.ems.view_controllers.dialogs.AssignPresenterDialog;
import com.group3.ems.view_controllers.dialogs.SessionEditDialog;
import com.group3.ems.view_controllers.dialogs.TicketGenDialog;
import com.group3.ems.view_models.EventViewModel;
import com.group3.ems.view_models.SessionViewModel;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class SessionsTabHelper {

    private static final Logger LOGGER = LoggerFactory.getLogger(SessionsTabHelper.class);
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final EventAdminController controller;
    private boolean isLoaded = false;

    private final ComboBox<EventViewModel> eventForSessionsComboBox;
    private final TextField sessionsSearchField;
    private final ComboBox<SessionStatus> sessionStatusFilterComboBox;
    private final TableView<SessionViewModel> sessionsTableView;
    private final TableColumn<SessionViewModel, String> sessionTitleCol;
    private final TableColumn<SessionViewModel, String> sessionDateTimeCol;
    private final TableColumn<SessionViewModel, String> sessionPresentersCol;
    private final TableColumn<SessionViewModel, String> sessionCapacityCol;
    private final TableColumn<SessionViewModel, String> sessionRegisteredCol;
    private final TableColumn<SessionViewModel, String> sessionAvailableCol;

    private final Runnable reloadAllEventCombos;
    private final Runnable reloadOverviewMetrics;

    public SessionsTabHelper(EventAdminController controller,
                             ComboBox<EventViewModel> eventForSessionsComboBox,
                             TextField sessionsSearchField,
                             ComboBox<SessionStatus> sessionStatusFilterComboBox,
                             TableView<SessionViewModel> sessionsTableView,
                             TableColumn<SessionViewModel, String> sessionTitleCol,
                             TableColumn<SessionViewModel, String> sessionDateTimeCol,
                             TableColumn<SessionViewModel, String> sessionPresentersCol,
                             TableColumn<SessionViewModel, String> sessionCapacityCol,
                             TableColumn<SessionViewModel, String> sessionRegisteredCol,
                             TableColumn<SessionViewModel, String> sessionAvailableCol,
                             Runnable reloadAllEventCombos,
                             Runnable reloadOverviewMetrics) {
        this.controller = Objects.requireNonNull(controller);
        this.eventForSessionsComboBox = eventForSessionsComboBox;
        this.sessionsSearchField = sessionsSearchField;
        this.sessionStatusFilterComboBox = sessionStatusFilterComboBox;
        this.sessionsTableView = sessionsTableView;
        this.sessionTitleCol = sessionTitleCol;
        this.sessionDateTimeCol = sessionDateTimeCol;
        this.sessionPresentersCol = sessionPresentersCol;
        this.sessionCapacityCol = sessionCapacityCol;
        this.sessionRegisteredCol = sessionRegisteredCol;
        this.sessionAvailableCol = sessionAvailableCol;
        this.reloadAllEventCombos = reloadAllEventCombos;
        this.reloadOverviewMetrics = reloadOverviewMetrics;
    }

    public void init() {
        configureEventCombo(eventForSessionsComboBox);

        if (sessionStatusFilterComboBox != null) {
            sessionStatusFilterComboBox.setItems(FXCollections.observableArrayList(SessionStatus.values()));
        }

        if (sessionTitleCol != null) sessionTitleCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        if (sessionDateTimeCol != null) sessionDateTimeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTimeRangeText()));
        if (sessionPresentersCol != null) sessionPresentersCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPresenterNames()));
        if (sessionCapacityCol != null) sessionCapacityCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getCapacity())));
        if (sessionRegisteredCol != null) sessionRegisteredCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getRegistered())));
        if (sessionAvailableCol != null) sessionAvailableCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getAvailable())));

        if (eventForSessionsComboBox != null) {
            eventForSessionsComboBox.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> loadSessionsForSelectedEventAsync());
        }
        if (sessionsSearchField != null) {
            sessionsSearchField.textProperty().addListener((obs, o, n) -> loadSessionsForSelectedEventAsync());
        }
        if (sessionStatusFilterComboBox != null) {
            sessionStatusFilterComboBox.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> loadSessionsForSelectedEventAsync());
        }
    }

    public void onAddSessionClicked() {
        if (eventForSessionsComboBox == null) return;
        EventViewModel ev = eventForSessionsComboBox.getSelectionModel().getSelectedItem();
        if (ev == null) return;
        SessionEditDialog dialog = new SessionEditDialog(null, null, controller);
        dialog.showAndWait().ifPresent(s -> {
            controller.createSession(s, ev.getId());
            loadSessionsForSelectedEventAsync();
            if (reloadOverviewMetrics != null) reloadOverviewMetrics.run();
        });
    }

    public void onEditSessionClicked() {
        if (eventForSessionsComboBox == null || sessionsTableView == null) return;
        EventViewModel ev = eventForSessionsComboBox.getSelectionModel().getSelectedItem();
        SessionViewModel sel = sessionsTableView.getSelectionModel().getSelectedItem();
        if (ev == null || sel == null) return;
        Session existing = controller.findSession(sel.getId()).orElse(null);
        SessionEditDialog dialog = new SessionEditDialog(existing, sel, controller);
        dialog.showAndWait().ifPresent(s -> {
            controller.updateSessionSchedule(sel.getId(), s.getStartTime(), s.getEndTime(), s.getVenue(), s.getCapacity());
            controller.updateSessionDetails(sel.getId(), s.getTitle(), s.getDescription(), s.getStatus());
            long adminId = LocalStorageUtil.loadCurrentUser().map(LocalStorageUtil.CurrentUserContext::personId).orElse(0L);
            controller.updateSessionBasePrice(sel.getId(), s.getBasePrice(), adminId);
            loadSessionsForSelectedEventAsync();
        });
    }

    public void onDeleteSessionClicked() {
        if (sessionsTableView == null) return;
        SessionViewModel sel = sessionsTableView.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm delete");
        confirm.setHeaderText("Delete selected session?");
        confirm.setContentText("Session: " + sel.getTitle());
        Optional<ButtonType> decision = confirm.showAndWait();
        if (decision.isEmpty() || decision.get() != ButtonType.OK) {
            return;
        }
        controller.deleteSessions(List.of(sel.getId()));
            loadSessionsForSelectedEventAsync();
        if (reloadOverviewMetrics != null) reloadOverviewMetrics.run();
    }

    public void onAssignPresenterClicked() {
        if (sessionsTableView == null) return;
        SessionViewModel sel = sessionsTableView.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        List<Person> allPresenters = controller.findPresenters();
        AssignPresenterDialog dialog = new AssignPresenterDialog(allPresenters);
        dialog.showAndWait().ifPresent(selectedPresenters -> {
            for (Person p : selectedPresenters) {
                controller.assignPresenterToSession(sel.getId(), p.getId());
            }
            loadSessionsForSelectedEventAsync();
        });
    }

    public void refreshAsync() {
        if (reloadAllEventCombos != null) reloadAllEventCombos.run();
        loadSessionsForSelectedEventAsync();
    }

    public void onRefreshSessionsClicked() {
        refreshAsync();
    }

    public void onSearchSessionsClicked() {
        loadSessionsForSelectedEventAsync();
    }

    public void onClearSessionFiltersClicked() {
        if (sessionsSearchField != null) sessionsSearchField.clear();
        if (sessionStatusFilterComboBox != null) sessionStatusFilterComboBox.getSelectionModel().clearSelection();
        loadSessionsForSelectedEventAsync();
    }

    public void onGenerateTicketsForSelectedSessionClicked() {
        if (sessionsTableView == null) return;
        SessionViewModel sel = sessionsTableView.getSelectionModel().getSelectedItem();
        if (sel == null) {
            new Alert(Alert.AlertType.INFORMATION, "Select a session first.").showAndWait();
            return;
        }
        TicketGenDialog dialog = new TicketGenDialog();
        dialog.showAndWait().ifPresent(cfg -> {
            int inserted = controller.generateTicketsForSession(sel.getId(), cfg.type(), cfg.price());
            new Alert(Alert.AlertType.INFORMATION, "Generated " + inserted + " ticket(s) for scheduled attendees.").showAndWait();
            if (reloadOverviewMetrics != null) reloadOverviewMetrics.run();
        });
    }

    public boolean isLoaded() {
        return isLoaded;
    }

    public void loadSessionsForSelectedEventAsync() {
        if (eventForSessionsComboBox == null || sessionsTableView == null) return;
        EventViewModel ev = eventForSessionsComboBox.getSelectionModel().getSelectedItem();
        if (ev == null) {
            sessionsTableView.setItems(FXCollections.observableArrayList());
            return;
        }

        String q = sessionsSearchField != null ? sessionsSearchField.getText() : null;
        SessionStatus st = sessionStatusFilterComboBox != null ? sessionStatusFilterComboBox.getSelectionModel().getSelectedItem() : null;
        Long eventId = ev.getId();

        Task<List<SessionViewModel>> task = new Task<List<SessionViewModel>>() {
            @Override
            protected List<SessionViewModel> call() throws Exception {
                List<Session> sessions = controller.findSessionsForEvent(eventId, q, st);
                List<Long> sessionIds = sessions.stream().map(Session::getId).toList();
                var registeredMap = controller.countRegisteredBySessionIds(sessionIds);
                var presenterNamesMap = controller.findPresenterNamesBySessionIds(sessionIds);
                return sessions.stream().map(s -> {
                    int reg = registeredMap.getOrDefault(s.getId(), 0);
                    int avail = Math.max(0, s.getCapacity() - reg);
                    String dt = (s.getStartTime() != null ? DT.format(s.getStartTime()) : "") + " - " + (s.getEndTime() != null ? DT.format(s.getEndTime()) : "");
                    String presenters = presenterNamesMap.getOrDefault(s.getId(), "");
                    SessionViewModel vm = new SessionViewModel(s.getId(), s.getTitle(), dt, presenters, s.getCapacity(), reg, avail);
                    vm.setVenue(s.getVenue());
                    vm.setStartTime(s.getStartTime());
                    vm.setEndTime(s.getEndTime());
                    return vm;
                }).toList();
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    sessionsTableView.setItems(FXCollections.observableArrayList(getValue()));
                    isLoaded = true;
                });
            }

            @Override
            protected void failed() {
                LOGGER.error("Failed to load sessions", getException());
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.ERROR,
                        "Failed to load sessions: " + getException().getMessage()).showAndWait();
                });
            }
        };
        new Thread(task).start();
    }

    public void loadSessionsForSelectedEvent() {
        loadSessionsForSelectedEventAsync();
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


