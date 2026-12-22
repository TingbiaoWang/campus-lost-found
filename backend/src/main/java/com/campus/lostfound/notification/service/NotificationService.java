package com.campus.lostfound.notification.service;

import com.campus.lostfound.notification.dto.NotificationPage;
import com.campus.lostfound.notification.repository.NotificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NotificationService {
    private final NotificationRepository notifications;

    public NotificationService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    public void send(long userId, String type, String title, String content, String targetPath) {
        sendOnce(userId, type, title, content, targetPath, null);
    }

    public void sendOnce(
            long userId,
            String type,
            String title,
            String content,
            String targetPath,
            String eventKey) {
        notifications.create(userId, type, title, content, targetPath, eventKey);
    }

    public NotificationPage list(long userId, boolean unreadOnly, int page, int size) {
        if (page < 1 || size < 1 || size > 100)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "分页参数无效");
        return new NotificationPage(
                notifications.list(userId, unreadOnly, page, size),
                notifications.count(userId, unreadOnly),
                page,
                size,
                unreadCount(userId));
    }

    public long unreadCount(long userId) {
        return notifications.count(userId, true);
    }

    public void markRead(long userId, Long id) {
        notifications.markRead(userId, id);
    }
}
