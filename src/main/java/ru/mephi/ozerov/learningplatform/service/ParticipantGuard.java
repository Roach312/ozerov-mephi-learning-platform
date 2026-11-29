package ru.mephi.ozerov.learningplatform.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.Role;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.exception.BusinessRuleException;
import ru.mephi.ozerov.learningplatform.repository.EnrollmentRepository;
import ru.mephi.ozerov.learningplatform.repository.UserRepository;

/** Проверки ролей и участия в курсе, общие для нескольких сервисов. */
@Component
@RequiredArgsConstructor
class ParticipantGuard {

    private final UserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;

    User requireStudent(Long userId) {
        return requireRole(userId, Role.STUDENT, "студентом");
    }

    User requireTeacher(Long userId) {
        return requireRole(userId, Role.TEACHER, "преподавателем");
    }

    void requireEnrolled(User student, Course course) {
        if (!enrollmentRepository.existsByStudentIdAndCourseId(student.getId(), course.getId())) {
            throw new BusinessRuleException("Студент «%s» не записан на курс «%s»"
                    .formatted(student.getName(), course.getTitle()));
        }
    }

    private User requireRole(Long userId, Role role, String roleName) {
        User user = userRepository.findRequired(userId);
        if (!user.hasRole(role)) {
            throw new BusinessRuleException("Пользователь «%s» (id=%d) не является %s"
                    .formatted(user.getName(), user.getId(), roleName));
        }
        return user;
    }
}
