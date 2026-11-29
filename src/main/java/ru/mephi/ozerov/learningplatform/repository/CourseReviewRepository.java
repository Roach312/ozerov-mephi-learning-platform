package ru.mephi.ozerov.learningplatform.repository;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.mephi.ozerov.learningplatform.entity.CourseReview;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;

public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {

    boolean existsByCourseIdAndStudentId(Long courseId, Long studentId);

    boolean existsByCourseId(Long courseId);

    long countByCourseId(Long courseId);

    @EntityGraph(attributePaths = {"student", "course"})
    List<CourseReview> findByCourseIdOrderByCreatedAtDesc(Long courseId);

    @Query("select avg(r.rating) from CourseReview r where r.course.id = :courseId")
    Double findAverageRating(Long courseId);

    default CourseReview findRequired(Long id) {
        return findById(id).orElseThrow(() -> NotFoundException.of("отзыв", id));
    }
}
