package ru.mephi.ozerov.learningplatform.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.mephi.ozerov.learningplatform.entity.Lesson;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;

public interface LessonRepository extends JpaRepository<Lesson, Long> {

    /** Инициализирует Lesson.assignments у всех уроков курса, уже находящихся в контексте персистентности. */
    @Query("select l from Lesson l left join fetch l.assignments where l.module.course.id = :courseId")
    List<Lesson> findAllWithAssignmentsByCourseId(Long courseId);

    List<Lesson> findByModuleIdOrderByOrderIndexAsc(Long moduleId);

    @EntityGraph(attributePaths = {"module", "module.course"})
    Optional<Lesson> findWithCourseById(Long id);

    @Query("select coalesce(max(l.orderIndex), 0) from Lesson l where l.module.id = :moduleId")
    int findMaxOrderIndex(Long moduleId);

    default Lesson findRequired(Long id) {
        return findById(id).orElseThrow(() -> NotFoundException.of("урок", id));
    }
}
