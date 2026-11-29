package ru.mephi.ozerov.learningplatform.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.mephi.ozerov.learningplatform.entity.Enrollment;
import ru.mephi.ozerov.learningplatform.entity.EnrollmentStatus;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    boolean existsByStudentIdAndCourseId(Long studentId, Long courseId);

    Optional<Enrollment> findByStudentIdAndCourseId(Long studentId, Long courseId);

    boolean existsByCourseId(Long courseId);

    long countByCourseId(Long courseId);

    @EntityGraph(attributePaths = {"student", "course"})
    List<Enrollment> findByCourseIdOrderByEnrolledAtAsc(Long courseId);

    @EntityGraph(attributePaths = {"student", "course"})
    List<Enrollment> findByStudentIdOrderByEnrolledAtDesc(Long studentId);

    @EntityGraph(attributePaths = {"student", "course"})
    Optional<Enrollment> findDetailedById(Long id);

    @Query("select e.student.id from Enrollment e where e.course.id = :courseId and e.status = :status")
    List<Long> findStudentIds(Long courseId, EnrollmentStatus status);

    @Query("select e.student.email from Enrollment e where e.course.id = :courseId and e.status = :status")
    List<String> findStudentEmails(Long courseId, EnrollmentStatus status);

    default Enrollment findRequired(Long id) {
        return findDetailedById(id).orElseThrow(() -> NotFoundException.of("запись на курс", id));
    }
}
