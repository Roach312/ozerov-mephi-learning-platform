package ru.mephi.ozerov.learningplatform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import ru.mephi.ozerov.learningplatform.dto.analytics.CourseLeaderboardResponse;
import ru.mephi.ozerov.learningplatform.dto.analytics.CourseProgress;
import ru.mephi.ozerov.learningplatform.dto.analytics.QuizStatisticsResponse;
import ru.mephi.ozerov.learningplatform.dto.analytics.StudentPerformanceResponse;
import ru.mephi.ozerov.learningplatform.dto.assignment.AssignmentRequest;
import ru.mephi.ozerov.learningplatform.dto.assignment.GradeSubmissionRequest;
import ru.mephi.ozerov.learningplatform.dto.assignment.SubmitAssignmentRequest;
import ru.mephi.ozerov.learningplatform.dto.quiz.QuizResponse;
import ru.mephi.ozerov.learningplatform.dto.quiz.TakeQuizRequest;
import ru.mephi.ozerov.learningplatform.dto.review.CreateReviewRequest;
import ru.mephi.ozerov.learningplatform.dto.review.ReviewResponse;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.exception.BusinessRuleException;
import ru.mephi.ozerov.learningplatform.exception.ConflictException;
import ru.mephi.ozerov.learningplatform.service.AnalyticsService;
import ru.mephi.ozerov.learningplatform.service.AssignmentService;
import ru.mephi.ozerov.learningplatform.service.QuizAttemptService;
import ru.mephi.ozerov.learningplatform.service.QuizService;
import ru.mephi.ozerov.learningplatform.service.ReviewService;
import ru.mephi.ozerov.learningplatform.service.SubmissionService;
import ru.mephi.ozerov.learningplatform.support.AbstractIntegrationTest;
import ru.mephi.ozerov.learningplatform.support.QuizFixtures;

/**
 * Курс: 2 задания по 10 баллов и тест из 2 вопросов (проходной балл 60%).
 * Итоговый процент курса = (сумма процентов за проверенные задания + лучшие проценты тестов) / (заданий + тестов).
 * <ul>
 *   <li>Алиса: задания 10/10 и 5/10, тест 100% → (100 + 50 + 100) / 3 = 83.3</li>
 *   <li>Борис: задание 10/10, тест 50%, затем 100% → (100 + 100) / 3 = 66.7</li>
 *   <li>Вера и Глеб: ничего не сдали → 0, делят третье место</li>
 * </ul>
 */
@DisplayName("Отзывы и аналитика: успеваемость, рейтинг, статистика тестов")
class ReviewAndAnalyticsIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private AnalyticsService analyticsService;

    @Autowired
    private AssignmentService assignmentService;

    @Autowired
    private SubmissionService submissionService;

    @Autowired
    private QuizService quizService;

    @Autowired
    private QuizAttemptService attemptService;

    private Course course;
    private User alice;
    private User bob;
    private User vera;
    private User gleb;
    private QuizResponse quiz;

    @BeforeEach
    void setUpCourseWithResults() {
        course = data.course(data.teacher(), 1, 1, 0);
        Long lessonId = course.getModules().get(0).getLessons().get(0).getId();
        alice = data.student();
        bob = data.student();
        vera = data.student();
        gleb = data.student();
        List.of(alice, bob, vera, gleb).forEach(s -> data.enroll(s, course));

        Long first = assignmentService.create(lessonId, new AssignmentRequest("Задание 1", null, null, 10)).id();
        Long second = assignmentService.create(lessonId,
                new AssignmentRequest("Задание 2", null, LocalDateTime.now().plusDays(1), 10)).id();
        quiz = quizService.create(course.getModules().get(0).getId(), QuizFixtures.twoQuestionQuiz("Итоговый тест"));

        gradedSubmission(first, alice, 10);
        gradedSubmission(second, alice, 5);
        gradedSubmission(first, bob, 10);
        takeQuiz(alice, true, true);
        takeQuiz(bob, true, false);
        takeQuiz(bob, true, true);
    }

    @Test
    @DisplayName("отзыв: только записанный студент и только один раз; средняя оценка считается в БД")
    void reviewRules() {
        User outsider = data.student();
        reviewService.create(course.getId(), new CreateReviewRequest(alice.getId(), 5, "Отлично"));
        Long bobReview = reviewService.create(course.getId(), new CreateReviewRequest(bob.getId(), 2, null)).id();

        assertThatThrownBy(() -> reviewService.create(course.getId(), new CreateReviewRequest(alice.getId(), 4, null)))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> reviewService.create(course.getId(), new CreateReviewRequest(outsider.getId(), 4, null)))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(reviewService.findByCourse(course.getId())).extracting(ReviewResponse::rating)
                .containsExactlyInAnyOrder(5, 2);

        reviewService.delete(bobReview);
        assertThat(reviewService.findByCourse(course.getId())).extracting(r -> r.student().id())
                .containsExactly(alice.getId());
    }

    @Test
    @DisplayName("рейтинг курса: сортировка по итоговому проценту, одинаковый результат — одинаковое место")
    void leaderboard() {
        CourseLeaderboardResponse leaderboard = analyticsService.courseLeaderboard(course.getId());

        List<CourseLeaderboardResponse.Entry> entries = leaderboard.entries();
        assertThat(entries).extracting(e -> e.student().id()).startsWith(alice.getId(), bob.getId());
        assertThat(entries).extracting(CourseLeaderboardResponse.Entry::rank).containsExactly(1, 2, 3, 3);
        assertThat(entries).extracting(e -> e.progress().courseScorePercent()).containsExactly(83.3, 66.7, 0.0, 0.0);
        assertThat(entries.subList(2, 4)).extracting(e -> e.student().id())
                .containsExactlyInAnyOrder(vera.getId(), gleb.getId());

        CourseProgress bobProgress = entries.get(1).progress();
        assertThat(bobProgress.assignmentsSubmitted()).isEqualTo(1);
        assertThat(bobProgress.quizzesTaken()).as("учитывается лучшая попытка, а не число попыток").isEqualTo(1);
        assertThat(bobProgress.averageQuizPercent()).isEqualTo(100.0);
    }

    @Test
    @DisplayName("успеваемость студента по всем его курсам")
    void studentPerformance() {
        Course emptyCourse = data.course(data.teacher(), 0, 0, 0);
        data.enroll(alice, emptyCourse);

        StudentPerformanceResponse performance = analyticsService.studentPerformance(alice.getId());

        assertThat(performance.courses()).hasSize(2);
        CourseProgress main = performance.courses().stream()
                .filter(c -> c.course().id().equals(course.getId()))
                .findFirst().orElseThrow().progress();
        assertThat(main).isEqualTo(new CourseProgress(2, 2, 2, 75.0, 1, 1, 1, 100.0, 83.3));
        CourseProgress empty = performance.courses().stream()
                .filter(c -> c.course().id().equals(emptyCourse.getId()))
                .findFirst().orElseThrow().progress();
        assertThat(empty.courseScorePercent()).isZero();
        assertThat(empty.averageAssignmentPercent()).isNull();
        assertThat(analyticsService.studentPerformance(data.student().getId()).courses()).isEmpty();
    }

    @Test
    @DisplayName("статистика теста: попытки, средний/мин/макс процент, доля сдавших и сложность вопросов")
    void quizStatistics() {
        QuizStatisticsResponse stats = analyticsService.quizStatistics(quiz.id());

        assertThat(stats.attempts()).isEqualTo(3);
        assertThat(stats.students()).isEqualTo(2);
        assertThat(stats.averagePercent()).isEqualTo(83.3);
        assertThat(stats.minPercent()).isEqualTo(50.0);
        assertThat(stats.maxPercent()).isEqualTo(100.0);
        assertThat(stats.passRatePercent()).isEqualTo(66.7);
        assertThat(stats.questions()).extracting(QuizStatisticsResponse.QuestionStatistics::correctRatePercent)
                .containsExactly(100.0, 66.7);
    }

    private void gradedSubmission(Long assignmentId, User student, int score) {
        Long id = submissionService.submit(assignmentId, new SubmitAssignmentRequest(student.getId(), "Решение")).id();
        submissionService.grade(id, new GradeSubmissionRequest(score, null));
    }

    private void takeQuiz(User student, boolean... correct) {
        attemptService.takeQuiz(quiz.id(), new TakeQuizRequest(student.getId(), QuizFixtures.answers(quiz, correct)));
    }
}
