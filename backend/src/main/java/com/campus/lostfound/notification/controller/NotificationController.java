package com.campus.lostfound.notification.controller;

import com.campus.lostfound.notification.dto.NotificationPage;
import com.campus.lostfound.notification.service.NotificationService;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notifications;

    public NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    public NotificationPage list(
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication auth) {
        return notifications.list((Long) auth.getPrincipal(), unreadOnly, page, size);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(Authentication auth) {
        return Map.of("count", notifications.unreadCount((Long) auth.getPrincipal()));
    }

    @PostMapping("/{id}/read")
    public void markRead(@PathVariable long id, Authentication auth) {
        notifications.markRead((Long) auth.getPrincipal(), id);
    }

    @PostMapping("/read-all")
    public void markAllRead(Authentication auth) {
        notifications.markRead((Long) auth.getPrincipal(), null);
    }
}
