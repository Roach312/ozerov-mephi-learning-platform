package ru.mephi.ozerov.learningplatform.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import ru.mephi.ozerov.learningplatform.entity.EnrollmentStatus;
import ru.mephi.ozerov.learningplatform.entity.NotificationType;
import ru.mephi.ozerov.learningplatform.event.AssignmentCreatedEvent;
import ru.mephi.ozerov.learningplatform.event.StudentEnrolledEvent;
import ru.mephi.ozerov.learningplatform.event.SubmissionGradedEvent;
import ru.mephi.ozerov.learningplatform.event.SubmissionReceivedEvent;
import ru.mephi.ozerov.learningplatform.repository.EnrollmentRepository;

/**
 * Превращает доменные события в уведомления. Слушатели синхронные и выполняются в транзакции
 * сервиса-источника: уведомление сохраняется тогда и только тогда, когда сохраняется само действие.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class NotificationEventListener {

    private final NotificationService notifications;
    private final EnrollmentRepository enrollmentRepository;

    @EventListener
    void on(StudentEnrolledEvent event) {
        notifications.notify(event.studentId(), NotificationType.ENROLLED,
                "Вы записаны на курс «%s»".formatted(event.courseTitle()));
    }

    @EventListener
    void on(AssignmentCreatedEvent event) {
        var studentIds = enrollmentRepository.findStudentIds(event.courseId(), EnrollmentStatus.ACTIVE);
        String message = "Новое задание «%s» в курсе «%s»".formatted(event.assignmentTitle(), event.courseTitle());
        studentIds.forEach(id -> notifications.notify(id, NotificationType.NEW_ASSIGNMENT, message));
        log.debug("New assignment notifications sent: courseId={}, recipients={}", event.courseId(), studentIds.size());
    }

    @EventListener
    void on(SubmissionReceivedEvent event) {
        notifications.notify(event.teacherId(), NotificationType.SUBMISSION_RECEIVED,
                "%s отправил(а) решение задания «%s»".formatted(event.studentName(), event.assignmentTitle()));
    }

    @EventListener
    void on(SubmissionGradedEvent event) {
        notifications.notify(event.studentId(), NotificationType.SUBMISSION_GRADED,
                "Решение задания «%s» проверено: %d из %d".formatted(
                        event.assignmentTitle(), event.score(), event.maxScore()));
    }
}
