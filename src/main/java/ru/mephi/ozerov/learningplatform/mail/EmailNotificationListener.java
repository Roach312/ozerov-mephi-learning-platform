package ru.mephi.ozerov.learningplatform.mail;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import ru.mephi.ozerov.learningplatform.entity.EnrollmentStatus;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.event.AssignmentCreatedEvent;
import ru.mephi.ozerov.learningplatform.event.SubmissionGradedEvent;
import ru.mephi.ozerov.learningplatform.repository.EnrollmentRepository;
import ru.mephi.ozerov.learningplatform.repository.UserRepository;

/**
 * Письма студентам после фиксации транзакции: новое задание и выставленная оценка.
 * Если SMTP недоступен, оценка и задание в базе уже сохранены.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailNotificationListener {

    private final EmailNotifier emailNotifier;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final TransactionTemplate transactions;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAssignmentCreated(AssignmentCreatedEvent event) {
        safely(() -> {
            List<String> recipients = transactions.execute(status ->
                    enrollmentRepository.findStudentEmails(event.courseId(), EnrollmentStatus.ACTIVE));
            if (recipients == null || recipients.isEmpty()) {
                return;
            }
            String subject = "Новое задание: " + event.assignmentTitle();
            String body = """
                    В курсе «%s» появилось задание «%s».
                    Откройте платформу и отправьте решение.
                    """.formatted(event.courseTitle(), event.assignmentTitle());
            recipients.forEach(email -> emailNotifier.send(email, subject, body));
        });
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSubmissionGraded(SubmissionGradedEvent event) {
        safely(() -> {
            String email = transactions.execute(status -> userRepository.findById(event.studentId())
                    .map(User::getEmail)
                    .orElse(null));
            if (email == null) {
                return;
            }
            emailNotifier.send(email,
                    "Оценено задание: " + event.assignmentTitle(),
                    "Ваше решение задания «%s» проверено: %d из %d.".formatted(
                            event.assignmentTitle(), event.score(), event.maxScore()));
        });
    }

    private void safely(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException ex) {
            log.error("Не удалось подготовить письмо", ex);
        }
    }
}
