package ru.mephi.ozerov.learningplatform.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.mephi.ozerov.learningplatform.entity.Quiz;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;
import ru.mephi.ozerov.learningplatform.repository.projection.CourseItemCount;

public interface QuizRepository extends JpaRepository<Quiz, Long> {

    boolean existsByModuleId(Long moduleId);

    Optional<Quiz> findByModuleId(Long moduleId);

    @EntityGraph(attributePaths = {"module", "module.course"})
    Optional<Quiz> findWithCourseById(Long id);

    @Query("""
            select new ru.mephi.ozerov.learningplatform.repository.projection.CourseItemCount(m.course.id, count(q))
              from Quiz q join q.module m
             where m.course.id in :courseIds
             group by m.course.id
            """)
    List<CourseItemCount> countByCourseIds(Collection<Long> courseIds);

    default Quiz findRequired(Long id) {
        return findWithCourseById(id).orElseThrow(() -> NotFoundException.of("тест", id));
    }
}
