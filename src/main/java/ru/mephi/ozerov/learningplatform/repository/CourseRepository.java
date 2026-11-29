package ru.mephi.ozerov.learningplatform.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;

public interface CourseRepository extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {

    /** Курс вместе с преподавателем, категорией и тегами — одним запросом. */
    @EntityGraph(attributePaths = {"teacher", "category", "tags"})
    Optional<Course> findDetailedById(Long id);

    /** Модули курса через JOIN FETCH: коллекция инициализирована и доступна после закрытия сессии. */
    @Query("select c from Course c left join fetch c.modules m left join fetch m.quiz where c.id = :id")
    Optional<Course> findWithModulesById(Long id);

    /**
     * Постраничный поиск. Связи many-to-one подтягиваются графом сущности: для них JOIN
     * не размножает строки, поэтому пагинация остаётся на стороне БД.
     */
    @Override
    @EntityGraph(attributePaths = {"teacher", "category"})
    Page<Course> findAll(Specification<Course> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"teacher", "category"})
    List<Course> findByCategoryIdOrderByTitleAsc(Long categoryId);

    @EntityGraph(attributePaths = {"teacher", "category"})
    List<Course> findByTeacherIdOrderByTitleAsc(Long teacherId);

    boolean existsByTeacherId(Long teacherId);

    boolean existsByCategoryId(Long categoryId);

    default Course findRequired(Long id) {
        return findById(id).orElseThrow(() -> NotFoundException.of("курс", id));
    }
}
