package ru.mephi.ozerov.learningplatform.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.mephi.ozerov.learningplatform.entity.CourseModule;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;

public interface CourseModuleRepository extends JpaRepository<CourseModule, Long> {

    /**
     * Модули курса с уроками и тестом. Уроки и задания нельзя забрать одним JOIN FETCH:
     * два List-«мешка» дают MultipleBagFetchException, поэтому задания грузятся отдельным запросом.
     * Тест подтягивается явно: обратную сторону 1-1 Hibernate иначе грузил бы по запросу на модуль.
     */
    @Query("""
            select m from CourseModule m
              left join fetch m.lessons
              left join fetch m.quiz
             where m.course.id = :courseId
             order by m.orderIndex
            """)
    List<CourseModule> findAllWithLessonsByCourseId(Long courseId);

    @Query("select m from CourseModule m left join fetch m.lessons left join fetch m.quiz where m.id = :id")
    Optional<CourseModule> findWithLessonsById(Long id);

    @EntityGraph(attributePaths = "course")
    Optional<CourseModule> findWithCourseById(Long id);

    @Query("select coalesce(max(m.orderIndex), 0) from CourseModule m where m.course.id = :courseId")
    int findMaxOrderIndex(Long courseId);

    default CourseModule findRequired(Long id) {
        return findById(id).orElseThrow(() -> NotFoundException.of("модуль", id));
    }
}
