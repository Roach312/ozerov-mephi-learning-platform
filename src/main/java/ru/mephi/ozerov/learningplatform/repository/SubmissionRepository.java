package ru.mephi.ozerov.learningplatform.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.mephi.ozerov.learningplatform.entity.Submission;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;
import ru.mephi.ozerov.learningplatform.repository.projection.AssignmentScoreRow;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    boolean existsByAssignmentIdAndStudentId(Long assignmentId, Long studentId);

    boolean existsByAssignmentId(Long assignmentId);

    boolean existsByAssignment_Lesson_Id(Long lessonId);

    boolean existsByAssignment_Lesson_Module_Id(Long moduleId);

    boolean existsByAssignment_Lesson_Module_Course_Id(Long courseId);

    @EntityGraph(attributePaths = {"assignment", "student"})
    Optional<Submission> findDetailedById(Long id);

    @EntityGraph(attributePaths = {"assignment", "student"})
    List<Submission> findByAssignmentIdOrderBySubmittedAtAsc(Long assignmentId);

    @EntityGraph(attributePaths = {"assignment", "student"})
    List<Submission> findByStudentIdOrderBySubmittedAtDesc(Long studentId);

    @Query("""
            select new ru.mephi.ozerov.learningplatform.repository.projection.AssignmentScoreRow(
                     m.course.id, s.student.id, count(s),
                     sum(case when s.status = ru.mephi.ozerov.learningplatform.entity.SubmissionStatus.GRADED then 1 else 0 end),
                     sum(case when s.status = ru.mephi.ozerov.learningplatform.entity.SubmissionStatus.GRADED
                              then s.score * 100.0 / a.maxScore else 0.0 end))
              from Submission s join s.assignment a join a.lesson l join l.module m
             where m.course.id = :courseId
             group by m.course.id, s.student.id
            """)
    List<AssignmentScoreRow> summarizeByCourse(Long courseId);

    @Query("""
            select new ru.mephi.ozerov.learningplatform.repository.projection.AssignmentScoreRow(
                     m.course.id, s.student.id, count(s),
                     sum(case when s.status = ru.mephi.ozerov.learningplatform.entity.SubmissionStatus.GRADED then 1 else 0 end),
                     sum(case when s.status = ru.mephi.ozerov.learningplatform.entity.SubmissionStatus.GRADED
                              then s.score * 100.0 / a.maxScore else 0.0 end))
              from Submission s join s.assignment a join a.lesson l join l.module m
             where s.student.id = :studentId
             group by m.course.id, s.student.id
            """)
    List<AssignmentScoreRow> summarizeByStudent(Long studentId);

    default Submission findRequired(Long id) {
        return findDetailedById(id).orElseThrow(() -> NotFoundException.of("решение", id));
    }
}
