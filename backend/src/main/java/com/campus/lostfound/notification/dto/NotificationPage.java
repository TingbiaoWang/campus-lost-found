package com.campus.lostfound.notification.dto;

import com.campus.lostfound.notification.model.Notification;
import java.util.List;

public record NotificationPage(
        List<Notification> items, long total, int page, int size, long unreadCount) {}
