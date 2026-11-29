package ru.mephi.ozerov.learningplatform.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.ozerov.learningplatform.dto.analytics.CourseLeaderboardResponse;
import ru.mephi.ozerov.learningplatform.dto.analytics.CourseProgress;
import ru.mephi.ozerov.learningplatform.dto.analytics.QuizStatisticsResponse;
import ru.mephi.ozerov.learningplatform.dto.analytics.StudentPerformanceResponse;
import ru.mephi.ozerov.learningplatform.dto.course.CourseRef;
import ru.mephi.ozerov.learningplatform.dto.user.UserRef;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.Enrollment;
import ru.mephi.ozerov.learningplatform.entity.Quiz;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.repository.AssignmentRepository;
import ru.mephi.ozerov.learningplatform.repository.CourseRepository;
import ru.mephi.ozerov.learningplatform.repository.EnrollmentRepository;
import ru.mephi.ozerov.learningplatform.repository.QuizAnswerRepository;
import ru.mephi.ozerov.learningplatform.repository.QuizRepository;
import ru.mephi.ozerov.learningplatform.repository.QuizSubmissionRepository;
import ru.mephi.ozerov.learningplatform.repository.SubmissionRepository;
import ru.mephi.ozerov.learningplatform.repository.UserRepository;
import ru.mephi.ozerov.learningplatform.repository.projection.AssignmentScoreRow;
import ru.mephi.ozerov.learningplatform.repository.projection.CourseItemCount;
import ru.mephi.ozerov.learningplatform.repository.projection.QuizBestAttemptRow;
import ru.mephi.ozerov.learningplatform.repository.projection.QuizStatsRow;

/**
 * Аналитика успеваемости. Все суммы и средние считает PostgreSQL агрегатными JPQL-запросами
 * (GROUP BY), в Java остаётся только сведение результатов в отчёт.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnalyticsService {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AssignmentRepository assignmentRepository;
    private final QuizRepository quizRepository;
    private final SubmissionRepository submissionRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;
    private final QuizAnswerRepository quizAnswerRepository;

    public StudentPerformanceResponse studentPerformance(Long studentId) {
        User student = userRepository.findRequired(studentId);
        List<Enrollment> enrollments = enrollmentRepository.findByStudentIdOrderByEnrolledAtDesc(studentId);
        if (enrollments.isEmpty()) {
            return new StudentPerformanceResponse(UserRef.from(student), List.of());
        }
        Set<Long> courseIds = enrollments.stream().map(e -> e.getCourse().getId()).collect(Collectors.toSet());
        Map<Long, Long> assignmentTotals = toMap(assignmentRepository.countByCourseIds(courseIds));
        Map<Long, Long> quizTotals = toMap(quizRepository.countByCourseIds(courseIds));
        Map<Long, AssignmentScoreRow> scoresByCourse = submissionRepository.summarizeByStudent(studentId).stream()
                .collect(Collectors.toMap(AssignmentScoreRow::courseId, Function.identity()));
        Map<Long, List<QuizBestAttemptRow>> quizzesByCourse = quizSubmissionRepository.findBestAttemptsByStudent(studentId)
                .stream()
                .collect(Collectors.groupingBy(QuizBestAttemptRow::courseId));

        List<StudentPerformanceResponse.CoursePerformance> courses = enrollments.stream()
                .map(e -> {
                    Long courseId = e.getCourse().getId();
                    CourseProgress progress = progress(
                            assignmentTotals.getOrDefault(courseId, 0L), quizTotals.getOrDefault(courseId, 0L),
                            scoresByCourse.get(courseId), quizzesByCourse.getOrDefault(courseId, List.of()));
                    return new StudentPerformanceResponse.CoursePerformance(
                            CourseRef.from(e.getCourse()), e.getStatus(), progress);
                })
                .toList();
        return new StudentPerformanceResponse(UserRef.from(student), courses);
    }

    public CourseLeaderboardResponse courseLeaderboard(Long courseId) {
        Course course = courseRepository.findRequired(courseId);
        long assignmentsTotal = sumCounts(assignmentRepository.countByCourseIds(List.of(courseId)));
        long quizzesTotal = sumCounts(quizRepository.countByCourseIds(List.of(courseId)));
        Map<Long, AssignmentScoreRow> scoresByStudent = submissionRepository.summarizeByCourse(courseId).stream()
                .collect(Collectors.toMap(AssignmentScoreRow::studentId, Function.identity()));
        Map<Long, List<QuizBestAttemptRow>> quizzesByStudent = quizSubmissionRepository.findBestAttemptsByCourse(courseId)
                .stream()
                .collect(Collectors.groupingBy(QuizBestAttemptRow::studentId));

        record Row(User student, CourseProgress progress) {
        }
        List<Row> rows = enrollmentRepository.findByCourseIdOrderByEnrolledAtAsc(courseId).stream()
                .map(e -> new Row(e.getStudent(), progress(assignmentsTotal, quizzesTotal,
                        scoresByStudent.get(e.getStudent().getId()),
                        quizzesByStudent.getOrDefault(e.getStudent().getId(), List.of()))))
                .sorted(Comparator.comparingDouble((Row r) -> r.progress().courseScorePercent()).reversed()
                        .thenComparing(r -> r.student().getName()))
                .toList();

        List<CourseLeaderboardResponse.Entry> entries = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            boolean tiesWithPrevious = i > 0
                    && rows.get(i - 1).progress().courseScorePercent() == row.progress().courseScorePercent();
            int rank = tiesWithPrevious ? entries.get(i - 1).rank() : i + 1;
            entries.add(new CourseLeaderboardResponse.Entry(rank, UserRef.from(row.student()), row.progress()));
        }
        return new CourseLeaderboardResponse(CourseRef.from(course), entries);
    }

    public QuizStatisticsResponse quizStatistics(Long quizId) {
        Quiz quiz = quizRepository.findRequired(quizId);
        QuizStatsRow stats = quizSubmissionRepository.findStats(quizId);
        long attempts = stats.attempts() == null ? 0 : stats.attempts();
        Double passRate = attempts == 0 ? null : round(nullToZero(stats.passedAttempts()) * 100.0 / attempts);
        List<QuizStatisticsResponse.QuestionStatistics> questions = quizAnswerRepository.findQuestionStats(quizId).stream()
                .map(q -> new QuizStatisticsResponse.QuestionStatistics(q.questionId(), q.text(), q.answers(),
                        nullToZero(q.correctAnswers()),
                        q.answers() == 0 ? 0 : round(nullToZero(q.correctAnswers()) * 100.0 / q.answers())))
                .toList();
        return new QuizStatisticsResponse(quiz.getId(), quiz.getTitle(), attempts, nullToZero(stats.students()),
                roundOrNull(stats.averagePercent()), roundOrNull(stats.minPercent()), roundOrNull(stats.maxPercent()),
                passRate, questions);
    }

    private static CourseProgress progress(long assignmentsTotal, long quizzesTotal,
                                           AssignmentScoreRow scores, List<QuizBestAttemptRow> quizzes) {
        long submitted = scores == null ? 0 : nullToZero(scores.submitted());
        long graded = scores == null ? 0 : nullToZero(scores.graded());
        double gradedPercentSum = scores == null || scores.gradedPercentSum() == null ? 0 : scores.gradedPercentSum();
        double quizPercentSum = quizzes.stream().mapToDouble(QuizBestAttemptRow::bestPercent).sum();
        int quizzesPassed = (int) quizzes.stream().filter(QuizBestAttemptRow::passed).count();

        long items = assignmentsTotal + quizzesTotal;
        double courseScore = items == 0 ? 0 : (gradedPercentSum + quizPercentSum) / items;
        return new CourseProgress(
                (int) assignmentsTotal, submitted, graded, graded == 0 ? null : round(gradedPercentSum / graded),
                (int) quizzesTotal, quizzes.size(), quizzesPassed,
                quizzes.isEmpty() ? null : round(quizPercentSum / quizzes.size()),
                round(courseScore));
    }

    private static Map<Long, Long> toMap(List<CourseItemCount> counts) {
        return counts.stream().collect(Collectors.toMap(CourseItemCount::courseId, CourseItemCount::count));
    }

    private static long sumCounts(List<CourseItemCount> counts) {
        return counts.stream().mapToLong(CourseItemCount::count).sum();
    }

    private static long nullToZero(Long value) {
        return value == null ? 0 : value;
    }

    private static Double roundOrNull(Double value) {
        return value == null ? null : round(value);
    }

    private static double round(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
