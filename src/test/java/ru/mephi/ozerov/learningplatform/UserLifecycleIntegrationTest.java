package ru.mephi.ozerov.learningplatform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.mephi.ozerov.learningplatform.dto.assignment.SubmitAssignmentRequest;
import ru.mephi.ozerov.learningplatform.dto.notification.NotificationResponse;
import ru.mephi.ozerov.learningplatform.dto.quiz.QuizResponse;
import ru.mephi.ozerov.learningplatform.dto.quiz.TakeQuizRequest;
import ru.mephi.ozerov.learningplatform.dto.review.CreateReviewRequest;
import ru.mephi.ozerov.learningplatform.dto.user.CreateUserRequest;
import ru.mephi.ozerov.learningplatform.dto.user.ProfileRequest;
import ru.mephi.ozerov.learningplatform.dto.user.UpdateUserRequest;
import ru.mephi.ozerov.learningplatform.dto.user.UserResponse;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.Role;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.exception.ConflictException;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;
import ru.mephi.ozerov.learningplatform.service.EnrollmentService;
import ru.mephi.ozerov.learningplatform.service.NotificationService;
import ru.mephi.ozerov.learningplatform.service.QuizAttemptService;
import ru.mephi.ozerov.learningplatform.service.QuizService;
import ru.mephi.ozerov.learningplatform.service.ReviewService;
import ru.mephi.ozerov.learningplatform.service.SubmissionService;
import ru.mephi.ozerov.learningplatform.service.UserService;
import ru.mephi.ozerov.learningplatform.support.AbstractIntegrationTest;
import ru.mephi.ozerov.learningplatform.support.QuizFixtures;

@DisplayName("Пользователи и профили: CRUD, связь 1-1, каскадное удаление")
class UserLifecycleIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private EnrollmentService enrollmentService;

    @Autowired
    private SubmissionService submissionService;

    @Autowired
    private QuizService quizService;

    @Autowired
    private QuizAttemptService attemptService;

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("пользователь создаётся вместе с профилем; email нормализуется")
    void createUserWithProfile() {
        UserResponse created = userService.create(new CreateUserRequest("  Анна  ", " Anna@Example.COM ", Role.STUDENT,
                "password", new ProfileRequest("Люблю базы данных", null, "+7 900 000-00-00", "Москва")));

        UserResponse loaded = userService.get(created.id());
        assertThat(loaded.name()).isEqualTo("Анна");
        assertThat(loaded.email()).isEqualTo("anna@example.com");
        assertThat(loaded.profile().city()).isEqualTo("Москва");
        assertThat(count("profiles")).isEqualTo(1);
    }

    @Test
    @DisplayName("email уникален без учёта регистра — 409")
    void duplicateEmailIsRejected() {
        userService.create(new CreateUserRequest("Анна", "anna@example.com", Role.STUDENT, "password", null));

        assertThatThrownBy(() -> userService.create(
                new CreateUserRequest("Другая Анна", "ANNA@example.com", Role.STUDENT, "password", null)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("профиль создаётся при первом обновлении и далее изменяется на месте")
    void updateProfileCreatesThenUpdates() {
        Long id = userService.create(new CreateUserRequest("Борис", "boris@example.com", Role.STUDENT, "password", null)).id();
        assertThat(userService.get(id).profile()).isNull();

        userService.updateProfile(id, new ProfileRequest("bio", null, null, "Казань"));
        userService.updateProfile(id, new ProfileRequest("new bio", null, null, "Самара"));

        assertThat(userService.get(id).profile().city()).isEqualTo("Самара");
        assertThat(count("profiles")).isEqualTo(1);
        assertThatThrownBy(() -> userService.updateProfile(999_999L, new ProfileRequest(null, null, null, null)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("обновление: занятый email и смена роли преподавателя с курсами запрещены")
    void updateRules() {
        User teacher = data.teacher();
        User student = data.student();
        data.course(teacher, 0, 0, 0);

        assertThatThrownBy(() -> userService.update(student.getId(),
                new UpdateUserRequest("Студент", teacher.getEmail(), Role.STUDENT)))
                .isInstanceOf(ConflictException.class).hasMessageContaining("занят");
        assertThatThrownBy(() -> userService.update(teacher.getId(),
                new UpdateUserRequest(teacher.getName(), teacher.getEmail(), Role.STUDENT)))
                .isInstanceOf(ConflictException.class).hasMessageContaining("закреплены курсы");

        UserResponse renamed = userService.update(student.getId(),
                new UpdateUserRequest("Новое имя", "new@test.local", Role.STUDENT));
        assertThat(renamed.name()).isEqualTo("Новое имя");
        assertThat(userService.findAll(Role.STUDENT)).extracting(UserResponse::email).containsExactly("new@test.local");
    }

    @Test
    @DisplayName("удаление студента удаляет профиль и всю его активность, но не курс и не данные других")
    void deleteStudentCascadesActivity() {
        User teacher = data.teacher();
        Course course = data.course(teacher, 1, 1, 1);
        Long assignmentId = course.getModules().get(0).getLessons().get(0).getAssignments().get(0).getId();
        QuizResponse quiz = quizService.create(course.getModules().get(0).getId(), QuizFixtures.twoQuestionQuiz("Тест"));
        Long studentId = userService.create(new CreateUserRequest("Вера", "vera@example.com", Role.STUDENT,
                "password", new ProfileRequest("bio", null, null, null))).id();
        enrollmentService.enroll(course.getId(), studentId);
        submissionService.submit(assignmentId, new SubmitAssignmentRequest(studentId, "Решение"));
        attemptService.takeQuiz(quiz.id(), new TakeQuizRequest(studentId, QuizFixtures.answers(quiz, true, true)));
        reviewService.create(course.getId(), new CreateReviewRequest(studentId, 5, null));

        userService.delete(studentId);

        assertThatThrownBy(() -> userService.get(studentId)).isInstanceOf(NotFoundException.class);
        assertThat(List.of("profiles", "enrollments", "submissions", "quiz_submissions", "quiz_answers",
                "quiz_answer_options", "course_reviews"))
                .allSatisfy(table -> assertThat(count(table)).as(table).isZero());
        assertThat(jdbc.queryForObject("select count(*) from notifications where recipient_id = ?", Long.class, studentId))
                .isZero();
        assertThat(notificationService.findForUser(teacher.getId(), false)).hasSize(1);
        assertThat(count("courses")).isEqualTo(1);
        assertThat(count("assignments")).isEqualTo(1);
        assertThat(count("answer_options")).isEqualTo(5);
    }

    @Test
    @DisplayName("преподавателя с курсами удалить нельзя (409), без курсов — можно")
    void deleteTeacherRules() {
        User teacher = data.teacher();
        User freeTeacher = data.teacher();
        data.course(teacher, 0, 0, 0);

        assertThatThrownBy(() -> userService.delete(teacher.getId()))
                .isInstanceOf(ConflictException.class).hasMessageContaining("закреплены курсы");
        userService.delete(freeTeacher.getId());

        assertThat(userService.findAll(Role.TEACHER)).extracting(UserResponse::id).containsExactly(teacher.getId());
    }

    @Test
    @DisplayName("уведомления: непрочитанные, отметка одного и всех")
    void notificationsCanBeMarkedRead() {
        User student = data.student();
        enrollmentService.enroll(data.course(data.teacher(), 0, 0, 0).getId(), student.getId());
        enrollmentService.enroll(data.course(data.teacher(), 0, 0, 0).getId(), student.getId());
        enrollmentService.enroll(data.course(data.teacher(), 0, 0, 0).getId(), student.getId());
        List<NotificationResponse> unread = notificationService.findForUser(student.getId(), true);
        assertThat(unread).hasSize(3);

        assertThat(notificationService.markRead(unread.get(0).id()).read()).isTrue();
        assertThat(notificationService.findForUser(student.getId(), true)).hasSize(2);
        assertThat(notificationService.markAllRead(student.getId())).isEqualTo(2);
        assertThat(notificationService.findForUser(student.getId(), true)).isEmpty();
        assertThat(notificationService.findForUser(student.getId(), false)).hasSize(3);
    }

    private long count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Long.class);
    }
}
