package com.group3.ems.services;

import com.group3.ems.models.Notification;
import com.group3.ems.repositories.NotificationRepository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * @author group3
 */
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = Objects.requireNonNull(notificationRepository);
    }

    public Optional<Notification> findById(long id) {
        return notificationRepository.findById(id);
    }

    public List<Notification> findByPersonId(long personId) {
        return notificationRepository.findByPersonId(personId);
    }

    public Notification save(Notification notification) {
        return notificationRepository.save(notification);
    }

    public void markAsRead(long id) {
        notificationRepository.markAsRead(id);
    }
}

