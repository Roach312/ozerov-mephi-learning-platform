package ru.mephi.ozerov.learningplatform.security;

import jakarta.persistence.EntityManager;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;

/** Идентификаторы владельцев без загрузки графа сущностей — только скалярные запросы. */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StaffLookup {

    private final EntityManager entityManager;

    public Long teacherOfCourse(Long courseId) {
        return oneLong("select c.teacher.id from Course c where c.id = :id", courseId, "курс");
    }

    public Long teacherOfModule(Long moduleId) {
        return oneLong("select m.course.teacher.id from CourseModule m where m.id = :id", moduleId, "модуль");
    }

    public Long teacherOfLesson(Long lessonId) {
        return oneLong("select l.module.course.teacher.id from Lesson l where l.id = :id", lessonId, "урок");
    }

    public Long teacherOfAssignment(Long assignmentId) {
        return oneLong("""
                select a.lesson.module.course.teacher.id from Assignment a where a.id = :id
                """, assignmentId, "задание");
    }

    public Long teacherOfQuiz(Long quizId) {
        return oneLong("select q.module.course.teacher.id from Quiz q where q.id = :id", quizId, "тест");
    }

    public Long teacherOfEnrollment(Long enrollmentId) {
        return oneLong("select e.course.teacher.id from Enrollment e where e.id = :id", enrollmentId, "запись на курс");
    }

    public Long recipientOfNotification(Long notificationId) {
        return oneLong("select n.recipient.id from Notification n where n.id = :id", notificationId, "уведомление");
    }

    public ActorPair reviewActors(Long reviewId) {
        return pair("""
                select r.student.id, r.course.teacher.id from CourseReview r where r.id = :id
                """, reviewId, "отзыв");
    }

    public ActorPair submissionActors(Long submissionId) {
        return pair("""
                select s.student.id, s.assignment.lesson.module.course.teacher.id
                  from Submission s where s.id = :id
                """, submissionId, "решение");
    }

    private Long oneLong(String jpql, Long id, String entity) {
        List<Long> ids = entityManager.createQuery(jpql, Long.class).setParameter("id", id).getResultList();
        if (ids.isEmpty() || ids.get(0) == null) {
            throw NotFoundException.of(entity, id);
        }
        return ids.get(0);
    }

    private ActorPair pair(String jpql, Long id, String entity) {
        @SuppressWarnings("unchecked")
        List<Object[]> rows = entityManager.createQuery(jpql).setParameter("id", id).getResultList();
        if (rows.isEmpty()) {
            throw NotFoundException.of(entity, id);
        }
        Object[] row = rows.get(0);
        return new ActorPair((Long) row[0], (Long) row[1]);
    }

    public record ActorPair(Long studentId, Long teacherId) {
    }
}
