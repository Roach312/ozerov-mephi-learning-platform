package ru.mephi.ozerov.learningplatform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import ru.mephi.ozerov.learningplatform.dto.assignment.AssignmentRequest;
import ru.mephi.ozerov.learningplatform.dto.assignment.AssignmentResponse;
import ru.mephi.ozerov.learningplatform.dto.assignment.GradeSubmissionRequest;
import ru.mephi.ozerov.learningplatform.dto.assignment.StudentAssignmentResponse;
import ru.mephi.ozerov.learningplatform.dto.assignment.SubmissionResponse;
import ru.mephi.ozerov.learningplatform.dto.assignment.SubmitAssignmentRequest;
import ru.mephi.ozerov.learningplatform.dto.notification.NotificationResponse;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.EnrollmentStatus;
import ru.mephi.ozerov.learningplatform.entity.NotificationType;
import ru.mephi.ozerov.learningplatform.entity.SubmissionStatus;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.exception.BusinessRuleException;
import ru.mephi.ozerov.learningplatform.exception.ConflictException;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;
import ru.mephi.ozerov.learningplatform.service.AssignmentService;
import ru.mephi.ozerov.learningplatform.service.EnrollmentService;
import ru.mephi.ozerov.learningplatform.service.NotificationService;
import ru.mephi.ozerov.learningplatform.service.SubmissionService;
import ru.mephi.ozerov.learningplatform.support.AbstractIntegrationTest;

@DisplayName("Задания и решения: отправка, проверка, списки, уведомления")
class AssignmentWorkflowIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private AssignmentService assignmentService;

    @Autowired
    private SubmissionService submissionService;

    @Autowired
    private EnrollmentService enrollmentService;

    @Autowired
    private NotificationService notificationService;

    private User teacher;
    private User alice;
    private User bob;
    private Course course;
    private Long lessonId;

    @BeforeEach
    void setUpCourse() {
        teacher = data.teacher();
        alice = data.student();
        bob = data.student();
        course = data.course(teacher, 1, 1, 0);
        lessonId = course.getModules().get(0).getLessons().get(0).getId();
        data.enroll(alice, course);
        data.enroll(bob, course);
    }

    @Test
    @DisplayName("новое задание: максимальный балл по умолчанию 100, уведомления получают только активные студенты")
    void createAssignmentNotifiesActiveStudents() {
        Long bobEnrollment = enrollmentService.findCoursesOfStudent(bob.getId()).get(0).id();
        enrollmentService.updateStatus(bobEnrollment, EnrollmentStatus.COMPLETED);

        AssignmentResponse assignment = assignmentService.create(lessonId,
                new AssignmentRequest("Эссе", "Опишите ORM", LocalDateTime.now().plusDays(3), null));

        assertThat(assignment.maxScore()).isEqualTo(100);
        assertThat(types(alice)).containsExactly(NotificationType.NEW_ASSIGNMENT);
        assertThat(types(bob)).isEmpty();
    }

    @Test
    @DisplayName("студент отправляет решение, преподаватель получает уведомление")
    void submitCreatesSubmissionAndNotifiesTeacher() {
        Long assignmentId = assignment(LocalDateTime.now().plusDays(1));

        SubmissionResponse submission = submissionService.submit(assignmentId,
                new SubmitAssignmentRequest(alice.getId(), "Моё решение"));

        assertThat(submission.status()).isEqualTo(SubmissionStatus.SUBMITTED);
        assertThat(submission.late()).isFalse();
        assertThat(submission.score()).isNull();
        assertThat(submission.student().id()).isEqualTo(alice.getId());
        assertThat(notificationService.findForUser(teacher.getId(), true))
                .extracting(NotificationResponse::type, NotificationResponse::message)
                .containsExactly(tuple(NotificationType.SUBMISSION_RECEIVED,
                        alice.getName() + " отправил(а) решение задания «Задание»"));
    }

    @Test
    @DisplayName("решение после дедлайна помечается как просроченное")
    void lateSubmissionIsFlagged() {
        Long assignmentId = assignment(LocalDateTime.now().minusHours(1));

        SubmissionResponse submission = submissionService.submit(assignmentId,
                new SubmitAssignmentRequest(alice.getId(), "Поздно, но сдал"));

        assertThat(submission.late()).isTrue();
    }

    @Test
    @DisplayName("второе решение того же задания запрещено (409)")
    void secondSubmissionIsRejected() {
        Long assignmentId = assignment(null);
        submissionService.submit(assignmentId, new SubmitAssignmentRequest(alice.getId(), "Первое"));

        assertThatThrownBy(() -> submissionService.submit(assignmentId,
                new SubmitAssignmentRequest(alice.getId(), "Второе")))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("уже отправил");
    }

    @Test
    @DisplayName("отправить решение может только записанный на курс студент")
    void onlyEnrolledStudentsCanSubmit() {
        Long assignmentId = assignment(null);
        User outsider = data.student();

        assertThatThrownBy(() -> submissionService.submit(assignmentId,
                new SubmitAssignmentRequest(outsider.getId(), "Решение")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("не записан");
        assertThatThrownBy(() -> submissionService.submit(assignmentId,
                new SubmitAssignmentRequest(teacher.getId(), "Решение")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("не является студентом");
        assertThatThrownBy(() -> submissionService.submit(999_999L,
                new SubmitAssignmentRequest(alice.getId(), "Решение")))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("проверка: оценка и отзыв сохраняются, студент получает уведомление; балл выше максимума — 400")
    void gradeSubmission() {
        Long assignmentId = assignment(null);
        Long submissionId = submissionService.submit(assignmentId,
                new SubmitAssignmentRequest(alice.getId(), "Решение")).id();

        assertThatThrownBy(() -> submissionService.grade(submissionId, new GradeSubmissionRequest(11, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("больше максимального балла 10");

        SubmissionResponse graded = submissionService.grade(submissionId, new GradeSubmissionRequest(8, "Хорошо"));

        assertThat(graded.status()).isEqualTo(SubmissionStatus.GRADED);
        assertThat(graded.score()).isEqualTo(8);
        assertThat(graded.feedback()).isEqualTo("Хорошо");
        assertThat(graded.gradedAt()).isNotNull();
        assertThat(submissionService.get(submissionId).score()).isEqualTo(8);
        assertThat(notificationService.findForUser(alice.getId(), false))
                .extracting(NotificationResponse::message)
                .contains("Решение задания «Задание» проверено: 8 из 10");
    }

    @Test
    @DisplayName("списки: решения по заданию для преподавателя и задания со статусами для студента")
    void listsForTeacherAndStudent() {
        Long first = assignment(null);
        Long second = assignment(null);
        Long aliceSubmission = submissionService.submit(first, new SubmitAssignmentRequest(alice.getId(), "A")).id();
        submissionService.submit(first, new SubmitAssignmentRequest(bob.getId(), "B"));
        submissionService.grade(aliceSubmission, new GradeSubmissionRequest(10, null));

        assertThat(submissionService.findByAssignment(first))
                .extracting(s -> s.student().name())
                .containsExactly(alice.getName(), bob.getName());
        assertThat(submissionService.findByStudent(alice.getId())).hasSize(1);

        List<StudentAssignmentResponse> aliceAssignments = assignmentService.findForStudent(alice.getId());
        assertThat(aliceAssignments).extracting(StudentAssignmentResponse::assignmentId).containsExactly(first, second);
        assertThat(aliceAssignments.get(0).submissionStatus()).isEqualTo(SubmissionStatus.GRADED);
        assertThat(aliceAssignments.get(0).score()).isEqualTo(10);
        assertThat(aliceAssignments.get(0).courseTitle()).isEqualTo(course.getTitle());
        assertThat(aliceAssignments.get(1).submissionId()).isNull();
        assertThat(assignmentService.findForStudent(data.student().getId())).isEmpty();
    }

    @Test
    @DisplayName("задание с решениями удалить нельзя, без решений — можно")
    void deleteAssignmentRules() {
        Long withSubmission = assignment(null);
        Long empty = assignment(null);
        submissionService.submit(withSubmission, new SubmitAssignmentRequest(alice.getId(), "Решение"));

        assertThatThrownBy(() -> assignmentService.delete(withSubmission)).isInstanceOf(ConflictException.class);

        assignmentService.delete(empty);
        assertThatThrownBy(() -> assignmentService.get(empty)).isInstanceOf(NotFoundException.class);
        assertThat(assignmentService.findByLesson(lessonId)).extracting(AssignmentResponse::id)
                .containsExactly(withSubmission);
    }

    private Long assignment(LocalDateTime dueDate) {
        return assignmentService.create(lessonId, new AssignmentRequest("Задание", "Условие", dueDate, 10)).id();
    }

    private List<NotificationType> types(User user) {
        return notificationService.findForUser(user.getId(), false).stream().map(NotificationResponse::type).toList();
    }
}
