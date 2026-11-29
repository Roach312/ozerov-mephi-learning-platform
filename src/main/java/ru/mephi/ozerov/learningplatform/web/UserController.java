package ru.mephi.ozerov.learningplatform.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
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
import ru.mephi.ozerov.learningplatform.dto.analytics.StudentPerformanceResponse;
import ru.mephi.ozerov.learningplatform.dto.assignment.StudentAssignmentResponse;
import ru.mephi.ozerov.learningplatform.dto.assignment.SubmissionResponse;
import ru.mephi.ozerov.learningplatform.dto.enrollment.EnrollmentResponse;
import ru.mephi.ozerov.learningplatform.dto.notification.NotificationResponse;
import ru.mephi.ozerov.learningplatform.dto.quiz.QuizResultResponse;
import ru.mephi.ozerov.learningplatform.dto.user.CreateUserRequest;
import ru.mephi.ozerov.learningplatform.dto.user.ProfileRequest;
import ru.mephi.ozerov.learningplatform.dto.user.ProfileResponse;
import ru.mephi.ozerov.learningplatform.dto.user.UpdateUserRequest;
import ru.mephi.ozerov.learningplatform.dto.user.UserResponse;
import ru.mephi.ozerov.learningplatform.entity.Role;
import ru.mephi.ozerov.learningplatform.security.AccessGuard;
import ru.mephi.ozerov.learningplatform.service.AnalyticsService;
import ru.mephi.ozerov.learningplatform.service.AssignmentService;
import ru.mephi.ozerov.learningplatform.service.EnrollmentService;
import ru.mephi.ozerov.learningplatform.service.NotificationService;
import ru.mephi.ozerov.learningplatform.service.QuizAttemptService;
import ru.mephi.ozerov.learningplatform.service.SubmissionService;
import ru.mephi.ozerov.learningplatform.service.UserService;

@Tag(name = "Пользователи", description = "Студенты, преподаватели, их курсы, работы и уведомления")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final EnrollmentService enrollmentService;
    private final AssignmentService assignmentService;
    private final SubmissionService submissionService;
    private final QuizAttemptService quizAttemptService;
    private final NotificationService notificationService;
    private final AnalyticsService analyticsService;
    private final AccessGuard access;

    @Operation(summary = "Создать пользователя (с профилем или без)")
    @PostMapping
    public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        access.requireAdmin();
        UserResponse user = userService.create(request);
        return ResponseEntity.created(URI.create("/api/users/" + user.id())).body(user);
    }

    @Operation(summary = "Список пользователей, опционально по роли")
    @GetMapping
    public List<UserResponse> findAll(@RequestParam(required = false) Role role) {
        access.requireStaff();
        return userService.findAll(role);
    }

    @Operation(summary = "Пользователь с профилем")
    @GetMapping("/{id}")
    public UserResponse get(@PathVariable Long id) {
        return userService.get(id);
    }

    @Operation(summary = "Обновить имя, email и роль")
    @PutMapping("/{id}")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        access.requireAdmin();
        return userService.update(id, request);
    }

    @Operation(summary = "Удалить пользователя вместе с его записями, решениями и результатами")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        access.requireAdmin();
        userService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Создать или обновить профиль")
    @PutMapping("/{id}/profile")
    public ProfileResponse updateProfile(@PathVariable Long id, @Valid @RequestBody ProfileRequest request) {
        access.requireSelfOrAdmin(id);
        return userService.updateProfile(id, request);
    }

    @Operation(summary = "Курсы, на которые записан студент")
    @GetMapping("/{id}/enrollments")
    public List<EnrollmentResponse> enrollments(@PathVariable Long id) {
        access.requireSelfOrStaff(id);
        return enrollmentService.findCoursesOfStudent(id);
    }

    @Operation(summary = "Задания студента по всем его курсам со статусом сдачи")
    @GetMapping("/{id}/assignments")
    public List<StudentAssignmentResponse> assignments(@PathVariable Long id) {
        access.requireSelfOrStaff(id);
        return assignmentService.findForStudent(id);
    }

    @Operation(summary = "Отправленные решения студента с оценками")
    @GetMapping("/{id}/submissions")
    public List<SubmissionResponse> submissions(@PathVariable Long id) {
        access.requireSelfOrStaff(id);
        return submissionService.findByStudent(id);
    }

    @Operation(summary = "Результаты тестов студента")
    @GetMapping("/{id}/quiz-results")
    public List<QuizResultResponse> quizResults(@PathVariable Long id) {
        access.requireSelfOrStaff(id);
        return quizAttemptService.findByStudent(id);
    }

    @Operation(summary = "Успеваемость студента по всем курсам")
    @GetMapping("/{id}/performance")
    public StudentPerformanceResponse performance(@PathVariable Long id) {
        access.requireSelfOrStaff(id);
        return analyticsService.studentPerformance(id);
    }

    @Operation(summary = "Уведомления пользователя")
    @GetMapping("/{id}/notifications")
    public List<NotificationResponse> notifications(@PathVariable Long id,
                                                    @RequestParam(defaultValue = "false") boolean unreadOnly) {
        access.requireSelfOrStaff(id);
        return notificationService.findForUser(id, unreadOnly);
    }

    @Operation(summary = "Отметить все уведомления прочитанными")
    @PostMapping("/{id}/notifications/read-all")
    public Map<String, Integer> markAllNotificationsRead(@PathVariable Long id) {
        access.requireSelfOrAdmin(id);
        return Map.of("updated", notificationService.markAllRead(id));
    }
}
