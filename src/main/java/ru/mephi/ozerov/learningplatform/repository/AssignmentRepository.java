package ru.mephi.ozerov.learningplatform.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.mephi.ozerov.learningplatform.entity.Assignment;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;
import ru.mephi.ozerov.learningplatform.repository.projection.CourseItemCount;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    @EntityGraph(attributePaths = {"lesson", "lesson.module", "lesson.module.course"})
    Optional<Assignment> findWithCourseById(Long id);

    List<Assignment> findByLessonIdOrderByIdAsc(Long lessonId);

    /**
     * Все задания курсов, на которые записан студент, вместе с цепочкой урок → модуль → курс.
     * {@code m.quiz} — обратная сторона 1-1: без fetch Hibernate догружал бы её для каждого модуля.
     */
    @Query("""
            select a from Assignment a
              join fetch a.lesson l
              join fetch l.module m
              left join fetch m.quiz
              join fetch m.course c
             where c.id in (select e.course.id from Enrollment e where e.student.id = :studentId)
             order by c.title, m.orderIndex, l.orderIndex, a.id
            """)
    List<Assignment> findAllForStudent(Long studentId);

    @Query("""
            select new ru.mephi.ozerov.learningplatform.repository.projection.CourseItemCount(m.course.id, count(a))
              from Assignment a join a.lesson l join l.module m
             where m.course.id in :courseIds
             group by m.course.id
            """)
    List<CourseItemCount> countByCourseIds(Collection<Long> courseIds);

    default Assignment findRequired(Long id) {
        return findById(id).orElseThrow(() -> NotFoundException.of("задание", id));
    }
}
