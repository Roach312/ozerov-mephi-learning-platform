package ru.mephi.ozerov.learningplatform.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import ru.mephi.ozerov.learningplatform.entity.Role;
import ru.mephi.ozerov.learningplatform.exception.ForbiddenException;
import ru.mephi.ozerov.learningplatform.exception.UnauthorizedException;

/**
 * Проверки роли и владельца объекта для REST-слоя.
 * Сервисы остаются без SecurityContext, чтобы ими можно было пользоваться из тестов и демо-данных.
 */
@Component
@RequiredArgsConstructor
public class AccessGuard {

    private final StaffLookup staff;

    public AuthPrincipal requireUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthPrincipal principal)) {
            throw new UnauthorizedException("Требуется аутентификация");
        }
        return principal;
    }

    public boolean isAdmin() {
        return requireUser().role() == Role.ADMIN;
    }

    public void requireAdmin() {
        if (requireUser().role() != Role.ADMIN) {
            throw new ForbiddenException("Операция доступна только администратору");
        }
    }

    public void requireStaff() {
        Role role = requireUser().role();
        if (role != Role.ADMIN && role != Role.TEACHER) {
            throw new ForbiddenException("Операция доступна преподавателю или администратору");
        }
    }

    public void requireSelfOrAdmin(Long userId) {
        AuthPrincipal me = requireUser();
        if (me.role() == Role.ADMIN || me.id().equals(userId)) {
            return;
        }
        throw new ForbiddenException("Изменить профиль может только его владелец или администратор");
    }

    /** Свои данные — любому пользователю, чужие — преподавателю и администратору. */
    public void requireSelfOrStaff(Long userId) {
        AuthPrincipal me = requireUser();
        if (me.role() == Role.ADMIN || me.role() == Role.TEACHER || me.id().equals(userId)) {
            return;
        }
        throw new ForbiddenException("Можно смотреть только свои данные");
    }

    /** Сдача работы, тест и отзыв: студент действует только от своего имени. */
    public void requireSelfStudentOrAdmin(Long studentId) {
        AuthPrincipal me = requireUser();
        if (me.role() == Role.ADMIN || (me.role() == Role.STUDENT && me.id().equals(studentId))) {
            return;
        }
        throw new ForbiddenException("Действие доступно только самому студенту или администратору");
    }

    /** Запись на курс: студент — только себя, преподаватель и администратор — любого студента. */
    public void requireCanManageEnrollment(Long studentId) {
        AuthPrincipal me = requireUser();
        if (me.role() == Role.ADMIN || me.role() == Role.TEACHER
                || (me.role() == Role.STUDENT && me.id().equals(studentId))) {
            return;
        }
        throw new ForbiddenException(
                "Записать на курс можно только себя, либо это делает преподаватель или администратор");
    }

    public void requireCanCreateCourse(Long teacherId) {
        AuthPrincipal me = requireUser();
        if (me.role() == Role.ADMIN) {
            return;
        }
        if (me.role() == Role.TEACHER && me.id().equals(teacherId)) {
            return;
        }
        throw new ForbiddenException("Создавать курс может преподаватель только от своего имени или администратор");
    }

    /** Преподаватель не может передать курс другому; это делает администратор. */
    public void requireTeacherReassignment(Long newTeacherId) {
        AuthPrincipal me = requireUser();
        if (me.role() == Role.ADMIN || me.id().equals(newTeacherId)) {
            return;
        }
        throw new ForbiddenException("Сменить преподавателя курса может только администратор");
    }

    public void requireCourseTeacher(Long courseId) {
        requireOwner(staff.teacherOfCourse(courseId), "Изменять курс может только его преподаватель или администратор");
    }

    public void requireModuleTeacher(Long moduleId) {
        requireOwner(staff.teacherOfModule(moduleId), "Изменять модуль может только преподаватель курса или администратор");
    }

    public void requireLessonTeacher(Long lessonId) {
        requireOwner(staff.teacherOfLesson(lessonId), "Изменять урок может только преподаватель курса или администратор");
    }

    public void requireAssignmentTeacher(Long assignmentId) {
        requireOwner(staff.teacherOfAssignment(assignmentId),
                "Задание доступно для изменения преподавателю курса или администратору");
    }

    public void requireQuizTeacher(Long quizId) {
        requireOwner(staff.teacherOfQuiz(quizId), "Тест доступен для изменения преподавателю курса или администратору");
    }

    public void requireEnrollmentTeacher(Long enrollmentId) {
        requireOwner(staff.teacherOfEnrollment(enrollmentId),
                "Статус записи может менять преподаватель курса или администратор");
    }

    public boolean revealAnswersForModule(Long moduleId) {
        return reveal(staff.teacherOfModule(moduleId));
    }

    public boolean revealAnswersForQuiz(Long quizId) {
        return reveal(staff.teacherOfQuiz(quizId));
    }

    public void requireCanReadSubmission(Long submissionId) {
        StaffLookup.ActorPair actors = staff.submissionActors(submissionId);
        AuthPrincipal me = requireUser();
        if (me.role() == Role.ADMIN || me.id().equals(actors.studentId())
                || (me.role() == Role.TEACHER && me.id().equals(actors.teacherId()))) {
            return;
        }
        throw new ForbiddenException("Решение доступно его автору, преподавателю курса и администратору");
    }

    public void requireCanGradeSubmission(Long submissionId) {
        requireOwner(staff.submissionActors(submissionId).teacherId(),
                "Оценивать работу может преподаватель курса или администратор");
    }

    public void requireCanDeleteReview(Long reviewId) {
        StaffLookup.ActorPair actors = staff.reviewActors(reviewId);
        AuthPrincipal me = requireUser();
        if (me.role() == Role.ADMIN || me.id().equals(actors.studentId())
                || (me.role() == Role.TEACHER && me.id().equals(actors.teacherId()))) {
            return;
        }
        throw new ForbiddenException("Удалить отзыв может его автор, преподаватель курса или администратор");
    }

    public void requireNotificationOwner(Long notificationId) {
        Long recipientId = staff.recipientOfNotification(notificationId);
        AuthPrincipal me = requireUser();
        if (me.role() == Role.ADMIN || me.id().equals(recipientId)) {
            return;
        }
        throw new ForbiddenException("Чужие уведомления недоступны");
    }

    private void requireOwner(Long teacherId, String message) {
        AuthPrincipal me = requireUser();
        if (me.role() == Role.ADMIN || (me.role() == Role.TEACHER && me.id().equals(teacherId))) {
            return;
        }
        throw new ForbiddenException(message);
    }

    private boolean reveal(Long teacherId) {
        AuthPrincipal me = requireUser();
        return me.role() == Role.ADMIN || (me.role() == Role.TEACHER && me.id().equals(teacherId));
    }
}
