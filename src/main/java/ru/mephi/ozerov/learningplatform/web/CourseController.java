package ru.mephi.ozerov.learningplatform.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.mephi.ozerov.learningplatform.dto.PageResponse;
import ru.mephi.ozerov.learningplatform.dto.analytics.CourseLeaderboardResponse;
import ru.mephi.ozerov.learningplatform.dto.content.CreateModuleRequest;
import ru.mephi.ozerov.learningplatform.dto.content.ModuleResponse;
import ru.mephi.ozerov.learningplatform.dto.course.CourseDetailsResponse;
import ru.mephi.ozerov.learningplatform.dto.course.CourseResponse;
import ru.mephi.ozerov.learningplatform.dto.course.CreateCourseRequest;
import ru.mephi.ozerov.learningplatform.dto.course.UpdateCourseRequest;
import ru.mephi.ozerov.learningplatform.dto.enrollment.EnrollmentResponse;
import ru.mephi.ozerov.learningplatform.dto.quiz.QuizResultResponse;
import ru.mephi.ozerov.learningplatform.dto.review.CreateReviewRequest;
import ru.mephi.ozerov.learningplatform.dto.review.ReviewResponse;
import ru.mephi.ozerov.learningplatform.security.AccessGuard;
import ru.mephi.ozerov.learningplatform.service.AnalyticsService;
import ru.mephi.ozerov.learningplatform.service.CourseService;
import ru.mephi.ozerov.learningplatform.service.EnrollmentService;
import ru.mephi.ozerov.learningplatform.service.ModuleService;
import ru.mephi.ozerov.learningplatform.service.QuizAttemptService;
import ru.mephi.ozerov.learningplatform.service.ReviewService;

@Tag(name = "Курсы", description = "Каталог, структура курса, запись студентов, отзывы и рейтинг")
@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;
    private final ModuleService moduleService;
    private final EnrollmentService enrollmentService;
    private final ReviewService reviewService;
    private final QuizAttemptService quizAttemptService;
    private final AnalyticsService analyticsService;
    private final AccessGuard access;

    @Operation(summary = "Создать курс (можно сразу с модулями и уроками)")
    @PostMapping
    public ResponseEntity<CourseDetailsResponse> create(@Valid @RequestBody CreateCourseRequest request) {
        access.requireCanCreateCourse(request.teacherId());
        CourseDetailsResponse course = courseService.create(request);
        return ResponseEntity.created(URI.create("/api/courses/" + course.id())).body(course);
    }

    @Operation(summary = "Каталог курсов с фильтрами и пагинацией")
    @GetMapping
    public PageResponse<CourseResponse> search(@RequestParam(required = false) String q,
                                               @RequestParam(required = false) Long categoryId,
                                               @RequestParam(required = false) Long teacherId,
                                               @RequestParam(required = false) String tag,
                                               @RequestParam(defaultValue = "0") @Min(0) int page,
                                               @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return courseService.search(q, categoryId, teacherId, tag,
                PageRequest.of(page, size, Sort.by("title").and(Sort.by("id"))));
    }

    @Operation(summary = "Курс с полной структурой: модули → уроки → задания, тесты")
    @GetMapping("/{id}")
    public CourseDetailsResponse get(@PathVariable Long id) {
        return courseService.getDetails(id);
    }

    @Operation(summary = "Обновить курс: описание, преподаватель, категория, теги")
    @PutMapping("/{id}")
    public CourseResponse update(@PathVariable Long id, @Valid @RequestBody UpdateCourseRequest request) {
        access.requireCourseTeacher(id);
        access.requireTeacherReassignment(request.teacherId());
        return courseService.update(id, request);
    }

    @Operation(summary = "Удалить курс вместе с контентом (запрещено, если есть активность студентов)")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        access.requireCourseTeacher(id);
        courseService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Модули курса с уроками")
    @GetMapping("/{id}/modules")
    public List<ModuleResponse> modules(@PathVariable Long id) {
        return moduleService.findByCourse(id);
    }

    @Operation(summary = "Добавить модуль в курс")
    @PostMapping("/{id}/modules")
    public ResponseEntity<ModuleResponse> addModule(@PathVariable Long id, @Valid @RequestBody CreateModuleRequest request) {
        access.requireCourseTeacher(id);
        ModuleResponse module = moduleService.addModule(id, request);
        return ResponseEntity.created(URI.create("/api/modules/" + module.id())).body(module);
    }

    @Operation(summary = "Записать студента на курс")
    @PostMapping("/{id}/enroll")
    public ResponseEntity<EnrollmentResponse> enroll(@PathVariable Long id, @RequestParam("user") Long userId) {
        access.requireCanManageEnrollment(userId);
        EnrollmentResponse enrollment = enrollmentService.enroll(id, userId);
        return ResponseEntity.created(URI.create("/api/enrollments/" + enrollment.id())).body(enrollment);
    }

    @Operation(summary = "Отписать студента от курса")
    @DeleteMapping("/{id}/enroll")
    public ResponseEntity<Void> unenroll(@PathVariable Long id, @RequestParam("user") Long userId) {
        access.requireCanManageEnrollment(userId);
        enrollmentService.unenroll(id, userId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Студенты, записанные на курс")
    @GetMapping("/{id}/students")
    public List<EnrollmentResponse> students(@PathVariable Long id) {
        access.requireCourseTeacher(id);
        return enrollmentService.findStudentsOfCourse(id);
    }

    @Operation(summary = "Отзывы о курсе")
    @GetMapping("/{id}/reviews")
    public List<ReviewResponse> reviews(@PathVariable Long id) {
        return reviewService.findByCourse(id);
    }

    @Operation(summary = "Оставить отзыв (только записанный студент, один раз)")
    @PostMapping("/{id}/reviews")
    public ResponseEntity<ReviewResponse> addReview(@PathVariable Long id, @Valid @RequestBody CreateReviewRequest request) {
        access.requireSelfStudentOrAdmin(request.studentId());
        ReviewResponse review = reviewService.create(id, request);
        return ResponseEntity.created(URI.create("/api/reviews/" + review.id())).body(review);
    }

    @Operation(summary = "Результаты всех тестов курса")
    @GetMapping("/{id}/quiz-results")
    public List<QuizResultResponse> quizResults(@PathVariable Long id) {
        access.requireCourseTeacher(id);
        return quizAttemptService.findByCourse(id);
    }

    @Operation(summary = "Рейтинг студентов курса")
    @GetMapping("/{id}/leaderboard")
    public CourseLeaderboardResponse leaderboard(@PathVariable Long id) {
        return analyticsService.courseLeaderboard(id);
    }
}
