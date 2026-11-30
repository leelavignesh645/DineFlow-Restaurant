package com.dineflow.dto.response;

import com.dineflow.entity.Notification;
import java.time.LocalDateTime;

public record NotificationDto(Long id, String title, String message, boolean seen, LocalDateTime createdAt) {
    public static NotificationDto of(Notification n) {
        return new NotificationDto(n.getId(), n.getTitle(), n.getMessage(), n.isSeen(), n.getCreatedAt());
    }
}
