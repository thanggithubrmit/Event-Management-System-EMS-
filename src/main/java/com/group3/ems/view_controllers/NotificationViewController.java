package com.group3.ems.view_controllers;

/**
 * @author group3
 */

import com.group3.ems.MainApp;
import com.group3.ems.controllers.EventControllerAPI;
import com.group3.ems.controllers.NotificationControllerAPI;
import com.group3.ems.models.Notification;
import com.group3.ems.models.enums.NotificationType;
import com.group3.ems.utils.LocalStorageUtil;
import com.group3.ems.view_models.EventViewModel;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

public class NotificationViewController {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationViewController.class);
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML
    private ListView<Notification> notificationsListView;
    @FXML
    private ComboBox<String> filterComboBox;
    @FXML
    private Label unreadCountLabel;

    private final NotificationControllerAPI notificationControllerAPI;
    private final EventControllerAPI eventControllerAPI;
    private final RootViewController root;

    private volatile List<Notification> all = List.of();

    public NotificationViewController() {
        this(null);
    }

    public NotificationViewController(RootViewController root) {
        this.root = root;
        this.notificationControllerAPI = MainApp.getAppConfig().getNotificationControllerAPI();
        this.eventControllerAPI = MainApp.getAppConfig().getEventControllerAPI();
    }

    @FXML
    public void initialize() {
        if (filterComboBox != null) {
            filterComboBox.getItems().setAll("All", "Unread", "Alerts", "Reminders");
            filterComboBox.getSelectionModel().selectFirst();
            filterComboBox.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> applyFilter());
        }

        if (notificationsListView != null) {
            notificationsListView.setCellFactory(this::buildCell);
            notificationsListView.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2) {
                    Notification sel = notificationsListView.getSelectionModel().getSelectedItem();
                    if (sel != null) {
                        onNotificationActivated(sel);
                    }
                }
            });
        }

        loadAsync();
    }

    @FXML
    private void onRefreshClicked() {
        loadAsync();
    }

    @FXML
    private void onMarkAsReadClicked() {
        Notification sel = notificationsListView != null ? notificationsListView.getSelectionModel().getSelectedItem() : null;
        if (sel == null) return;
        runAsync(() -> {
            notificationControllerAPI.markAsRead(sel.getId());
            return null;
        }, this::loadAsync);
    }

    @FXML
    private void onDeleteClicked() {
        Notification sel = notificationsListView != null ? notificationsListView.getSelectionModel().getSelectedItem() : null;
        if (sel == null) return;
        runAsync(() -> {
            notificationControllerAPI.deleteNotification(sel.getId());
            return null;
        }, this::loadAsync);
    }

    @FXML
    private void onMarkAllAsReadClicked() {
        runAsync(() -> {
            notificationControllerAPI.markAllAsRead();
            return null;
        }, this::loadAsync);
    }

    @FXML
    private void onDeleteAllReadClicked() {
        runAsync(() -> {
            notificationControllerAPI.deleteAllReadNotifications();
            return null;
        }, this::loadAsync);
    }

    private void loadAsync() {
        runAsync(notificationControllerAPI::getNotificationsForCurrentUser, list -> {
            all = list != null ? list : List.of();
            applyFilter();
            updateUnreadBadge();
            refreshNavbarBadge();
        });
    }

    private void applyFilter() {
        String f = filterComboBox != null ? filterComboBox.getSelectionModel().getSelectedItem() : "All";
        List<Notification> filtered = all;
        if ("Unread".equalsIgnoreCase(f)) {
            filtered = all.stream().filter(n -> n != null && !n.isRead()).toList();
        } else if ("Alerts".equalsIgnoreCase(f)) {
            filtered = all.stream().filter(n -> n != null && n.getType() == NotificationType.ALERT).toList();
        } else if ("Reminders".equalsIgnoreCase(f)) {
            filtered = all.stream().filter(n -> n != null && n.getType() == NotificationType.REMINDER).toList();
        }
        if (notificationsListView != null) {
            notificationsListView.getItems().setAll(filtered);
        }
        updateUnreadBadge();
    }

    private void updateUnreadBadge() {
        if (unreadCountLabel == null) return;
        long unread = all.stream().filter(Objects::nonNull).filter(n -> !n.isRead()).count();
        boolean show = unread > 0;
        unreadCountLabel.setVisible(show);
        unreadCountLabel.setManaged(show);
        if (show) {
            unreadCountLabel.setText(unread + " unread");
        }
    }

    private void refreshNavbarBadge() {
        try {
            if (root != null) {
                root.refreshNavbar();
            }
        } catch (Exception ignored) {
        }
    }

    private void onNotificationActivated(Notification n) {
        // Mark as read (best-effort, async)
        if (!n.isRead()) {
            runAsync(() -> {
                notificationControllerAPI.markAsRead(n.getId());
                return null;
            }, this::loadAsync);
        }

        String type = n.getRelatedEntityType();
        Long id = n.getRelatedEntityId();
        if (type == null || id == null) return;

        try {
            if ("EVENT".equalsIgnoreCase(type)) {
                eventControllerAPI.getEventById(id).ifPresent(ev -> {
                    if (root != null) {
                        root.showEventDetail(EventViewModel.fromEvent(ev));
                    } else {
                        MainApp.switchScene("/views/root.fxml");
                    }
                });
                return;
            }
            if ("SESSION".equalsIgnoreCase(type)) {
                // Navigate to the parent event detail (best available "session details" in current UI)
                eventControllerAPI.getSessionById(id).ifPresent(s -> {
                    eventControllerAPI.getEventById(s.getEventId()).ifPresent(ev -> {
                        if (root != null) {
                            root.showEventDetail(EventViewModel.fromEvent(ev));
                        } else {
                            MainApp.switchScene("/views/root.fxml");
                        }
                    });
                });
                return;
            }
            if ("TICKET".equalsIgnoreCase(type)) {
                // Ticket list lives in attendee dashboard
                if (LocalStorageUtil.getCurrentRoleOrAnonymous().name().equals("ATTENDEE")) {
                    MainApp.switchScene("/views/attendee-dashboard.fxml");
                }
            }
        } catch (Exception ex) {
            LOGGER.warn("Failed to navigate from notification {}", n.getId(), ex);
        }
    }

    private ListCell<Notification> buildCell(ListView<Notification> lv) {
        return new ListCell<>() {
            @Override
            protected void updateItem(Notification n, boolean empty) {
                super.updateItem(n, empty);
                if (empty || n == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }

                Label title = new Label(n.getTitle() != null ? n.getTitle() : "");
                title.getStyleClass().add("card-title");
                title.setStyle(n.isRead() ? "-fx-font-weight: 700;" : "-fx-font-weight: 900;");

                Label msg = new Label(n.getMessage() != null ? n.getMessage() : "");
                msg.getStyleClass().add("subtitle-label");
                msg.setWrapText(true);

                String metaText = (n.getCreatedAt() != null ? DT.format(n.getCreatedAt()) : "")
                        + (n.getType() != null ? (" • " + n.getType().name()) : "");
                Label meta = new Label(metaText.trim());
                meta.getStyleClass().add("subtitle-label");
                meta.setStyle("-fx-text-fill: rgba(148,163,184,0.85);");

                VBox left = new VBox(4, title, msg, meta);
                HBox.setHgrow(left, Priority.ALWAYS);

                Label unreadDot = new Label(n.isRead() ? "" : "●");
                unreadDot.setStyle(n.isRead()
                        ? "-fx-text-fill: transparent;"
                        : "-fx-text-fill: #ef4444; -fx-font-size: 12px; -fx-padding: 4 0 0 10;");

                HBox row = new HBox(10, left, unreadDot);
                row.getStyleClass().add("card");
                row.setStyle("-fx-padding: 10; -fx-background-insets: 0; -fx-border-insets: 0;");
                setGraphic(row);
            }
        };
    }

    private <T> void runAsync(TaskCallable<T> work, UiConsumer<T> onSuccess) {
        Task<T> t = new Task<>() {
            @Override
            protected T call() {
                return work.call();
            }
        };
        t.setOnSucceeded(e -> Platform.runLater(() -> onSuccess.accept(t.getValue())));
        t.setOnFailed(e -> {
            Throwable ex = t.getException();
            LOGGER.warn("Notification UI task failed", ex);
            Platform.runLater(() -> showError(ex));
        });
        new Thread(t).start();
    }

    private void runAsync(TaskCallable<Void> work, Runnable onSuccess) {
        runAsync(work, v -> onSuccess.run());
    }

    private void showError(Throwable ex) {
        String msg = ex != null && ex.getMessage() != null ? ex.getMessage() : "Operation failed";
        new Alert(Alert.AlertType.ERROR, msg).showAndWait();
    }

    @FunctionalInterface
    private interface TaskCallable<T> {
        T call();
    }

    @FunctionalInterface
    private interface UiConsumer<T> {
        void accept(T value);
    }
}

