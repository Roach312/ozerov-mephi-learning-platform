package ru.mephi.ozerov.learningplatform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import ru.mephi.ozerov.learningplatform.dto.enrollment.EnrollmentResponse;
import ru.mephi.ozerov.learningplatform.dto.notification.NotificationResponse;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.EnrollmentStatus;
import ru.mephi.ozerov.learningplatform.entity.NotificationType;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.exception.BusinessRuleException;
import ru.mephi.ozerov.learningplatform.exception.ConflictException;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;
import ru.mephi.ozerov.learningplatform.service.EnrollmentService;
import ru.mephi.ozerov.learningplatform.service.NotificationService;
import ru.mephi.ozerov.learningplatform.support.AbstractIntegrationTest;

@DisplayName("Запись студентов на курсы")
class EnrollmentServiceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private EnrollmentService enrollmentService;

    @Autowired
    private NotificationService notificationService;

    @Test
    @DisplayName("запись создаётся со статусом ACTIVE, студент получает уведомление")
    void enrollCreatesActiveEnrollmentAndNotification() {
        User student = data.student();
        Course course = data.course(data.teacher(), 0, 0, 0);

        EnrollmentResponse enrollment = enrollmentService.enroll(course.getId(), student.getId());

        assertThat(enrollment.status()).isEqualTo(EnrollmentStatus.ACTIVE);
        assertThat(enrollment.enrolledAt()).isNotNull();
        assertThat(enrollment.course().title()).isEqualTo(course.getTitle());
        assertThat(notificationService.findForUser(student.getId(), true))
                .extracting(NotificationResponse::type, NotificationResponse::message)
                .containsExactly(tuple(NotificationType.ENROLLED, "Вы записаны на курс «" + course.getTitle() + "»"));
    }

    @Test
    @DisplayName("повторная запись на тот же курс — 409")
    void duplicateEnrollmentIsRejected() {
        User student = data.student();
        Course course = data.course(data.teacher(), 0, 0, 0);
        enrollmentService.enroll(course.getId(), student.getId());

        assertThatThrownBy(() -> enrollmentService.enroll(course.getId(), student.getId()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("уже записан");
    }

    @Test
    @DisplayName("записать можно только существующего студента на существующий курс")
    void enrollValidatesParticipants() {
        User teacher = data.teacher();
        Course course = data.course(teacher, 0, 0, 0);

        assertThatThrownBy(() -> enrollmentService.enroll(course.getId(), teacher.getId()))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("не является студентом");
        assertThatThrownBy(() -> enrollmentService.enroll(999_999L, data.student().getId()))
                .isInstanceOf(NotFoundException.class).hasMessageContaining("курс");
        assertThatThrownBy(() -> enrollmentService.enroll(course.getId(), 999_999L))
                .isInstanceOf(NotFoundException.class).hasMessageContaining("пользователь");
    }

    @Test
    @DisplayName("студенты курса и курсы студента")
    void listsStudentsOfCourseAndCoursesOfStudent() {
        User alice = data.student();
        User bob = data.student();
        Course hibernate = data.course(data.teacher(), 0, 0, 0);
        Course spring = data.course(data.teacher(), 0, 0, 0);
        enrollmentService.enroll(hibernate.getId(), alice.getId());
        enrollmentService.enroll(hibernate.getId(), bob.getId());
        enrollmentService.enroll(spring.getId(), alice.getId());

        assertThat(enrollmentService.findStudentsOfCourse(hibernate.getId()))
                .extracting(e -> e.student().name())
                .containsExactly(alice.getName(), bob.getName());
        assertThat(enrollmentService.findCoursesOfStudent(alice.getId()))
                .extracting(e -> e.course().title())
                .containsExactlyInAnyOrder(hibernate.getTitle(), spring.getTitle());
        assertThat(enrollmentService.findCoursesOfStudent(bob.getId())).hasSize(1);
        assertThatThrownBy(() -> enrollmentService.findStudentsOfCourse(999_999L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("отписка удаляет запись; отписать незаписанного — 404")
    void unenroll() {
        User student = data.student();
        Course course = data.course(data.teacher(), 0, 0, 0);
        enrollmentService.enroll(course.getId(), student.getId());

        enrollmentService.unenroll(course.getId(), student.getId());

        assertThat(enrollmentService.findStudentsOfCourse(course.getId())).isEmpty();
        assertThatThrownBy(() -> enrollmentService.unenroll(course.getId(), student.getId()))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("не записан");
    }

    @Test
    @DisplayName("статус записи можно сменить на COMPLETED")
    void updateStatus() {
        User student = data.student();
        Course course = data.course(data.teacher(), 0, 0, 0);
        Long enrollmentId = enrollmentService.enroll(course.getId(), student.getId()).id();

        EnrollmentResponse updated = enrollmentService.updateStatus(enrollmentId, EnrollmentStatus.COMPLETED);

        assertThat(updated.status()).isEqualTo(EnrollmentStatus.COMPLETED);
        assertThat(enrollmentService.findCoursesOfStudent(student.getId()).get(0).status())
                .isEqualTo(EnrollmentStatus.COMPLETED);
    }
}
