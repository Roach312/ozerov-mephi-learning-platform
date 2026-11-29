package ru.mephi.ozerov.learningplatform.dto.notification;

import java.time.LocalDateTime;
import ru.mephi.ozerov.learningplatform.entity.Notification;
import ru.mephi.ozerov.learningplatform.entity.NotificationType;

public record NotificationResponse(
        Long id,
        NotificationType type,
        String message,
        boolean read,
        LocalDateTime createdAt) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(notification.getId(), notification.getType(), notification.getMessage(),
                notification.isRead(), notification.getCreatedAt());
    }
}
