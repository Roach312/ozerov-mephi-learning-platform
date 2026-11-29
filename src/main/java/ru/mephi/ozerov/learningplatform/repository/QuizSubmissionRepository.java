package ru.mephi.ozerov.learningplatform.repository;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.mephi.ozerov.learningplatform.entity.QuizSubmission;
import ru.mephi.ozerov.learningplatform.repository.projection.QuizBestAttemptRow;
import ru.mephi.ozerov.learningplatform.repository.projection.QuizStatsRow;

public interface QuizSubmissionRepository extends JpaRepository<QuizSubmission, Long> {

    boolean existsByQuizId(Long quizId);

    boolean existsByQuiz_Module_Id(Long moduleId);

    boolean existsByQuiz_Module_Course_Id(Long courseId);

    @EntityGraph(attributePaths = {"quiz", "student"})
    List<QuizSubmission> findByStudentIdOrderByTakenAtDesc(Long studentId);

    @EntityGraph(attributePaths = {"quiz", "student"})
    List<QuizSubmission> findByQuizIdOrderByTakenAtDesc(Long quizId);

    @EntityGraph(attributePaths = {"quiz", "student"})
    List<QuizSubmission> findByQuiz_Module_Course_IdOrderByTakenAtDesc(Long courseId);

    @Query("""
            select new ru.mephi.ozerov.learningplatform.repository.projection.QuizBestAttemptRow(
                     m.course.id, qs.student.id, q.id,
                     max(qs.score * 100.0 / qs.maxScore),
                     sum(case when qs.passed = true then 1 else 0 end))
              from QuizSubmission qs join qs.quiz q join q.module m
             where m.course.id = :courseId
             group by m.course.id, qs.student.id, q.id
            """)
    List<QuizBestAttemptRow> findBestAttemptsByCourse(Long courseId);

    @Query("""
            select new ru.mephi.ozerov.learningplatform.repository.projection.QuizBestAttemptRow(
                     m.course.id, qs.student.id, q.id,
                     max(qs.score * 100.0 / qs.maxScore),
                     sum(case when qs.passed = true then 1 else 0 end))
              from QuizSubmission qs join qs.quiz q join q.module m
             where qs.student.id = :studentId
             group by m.course.id, qs.student.id, q.id
            """)
    List<QuizBestAttemptRow> findBestAttemptsByStudent(Long studentId);

    @Query("""
            select new ru.mephi.ozerov.learningplatform.repository.projection.QuizStatsRow(
                     count(qs), count(distinct qs.student.id),
                     avg(qs.score * 100.0 / qs.maxScore),
                     min(qs.score * 100.0 / qs.maxScore),
                     max(qs.score * 100.0 / qs.maxScore),
                     sum(case when qs.passed = true then 1 else 0 end))
              from QuizSubmission qs
             where qs.quiz.id = :quizId
            """)
    QuizStatsRow findStats(Long quizId);
}
