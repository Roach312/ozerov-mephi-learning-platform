package ru.mephi.ozerov.learningplatform.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.ozerov.learningplatform.dto.notification.NotificationResponse;
import ru.mephi.ozerov.learningplatform.entity.Notification;
import ru.mephi.ozerov.learningplatform.entity.NotificationType;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;
import ru.mephi.ozerov.learningplatform.repository.NotificationRepository;
import ru.mephi.ozerov.learningplatform.repository.UserRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    /** getReferenceById не делает SELECT пользователя: для внешнего ключа достаточно прокси с id. */
    @Transactional
    public void notify(Long userId, NotificationType type, String message) {
        notificationRepository.save(new Notification(userRepository.getReferenceById(userId), type, message));
    }

    public List<NotificationResponse> findForUser(Long userId, boolean unreadOnly) {
        if (!userRepository.existsById(userId)) {
            throw NotFoundException.of("пользователь", userId);
        }
        List<Notification> notifications = unreadOnly
                ? notificationRepository.findByRecipientIdAndReadFalseOrderByCreatedAtDescIdDesc(userId)
                : notificationRepository.findByRecipientIdOrderByCreatedAtDescIdDesc(userId);
        return notifications.stream().map(NotificationResponse::from).toList();
    }

    @Transactional
    public NotificationResponse markRead(Long notificationId) {
        Notification notification = notificationRepository.findRequired(notificationId);
        notification.setRead(true);
        return NotificationResponse.from(notification);
    }

    @Transactional
    public int markAllRead(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw NotFoundException.of("пользователь", userId);
        }
        return notificationRepository.markAllRead(userId);
    }
}
