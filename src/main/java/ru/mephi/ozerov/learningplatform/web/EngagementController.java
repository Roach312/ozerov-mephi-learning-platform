package ru.mephi.ozerov.learningplatform.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import ru.mephi.ozerov.learningplatform.dto.enrollment.EnrollmentResponse;
import ru.mephi.ozerov.learningplatform.dto.enrollment.UpdateEnrollmentStatusRequest;
import ru.mephi.ozerov.learningplatform.dto.notification.NotificationResponse;
import ru.mephi.ozerov.learningplatform.security.AccessGuard;
import ru.mephi.ozerov.learningplatform.service.EnrollmentService;
import ru.mephi.ozerov.learningplatform.service.NotificationService;
import ru.mephi.ozerov.learningplatform.service.ReviewService;

@Tag(name = "Записи, отзывы, уведомления", description = "Операции над отдельными записями на курс, отзывами и уведомлениями")
@RestController
@RequiredArgsConstructor
public class EngagementController {

    private final EnrollmentService enrollmentService;
    private final ReviewService reviewService;
    private final NotificationService notificationService;
    private final AccessGuard access;

    @Operation(summary = "Сменить статус записи на курс (ACTIVE / COMPLETED)")
    @PatchMapping("/api/enrollments/{id}")
    public EnrollmentResponse updateEnrollmentStatus(@PathVariable Long id,
                                                     @Valid @RequestBody UpdateEnrollmentStatusRequest request) {
        access.requireEnrollmentTeacher(id);
        return enrollmentService.updateStatus(id, request.status());
    }

    @Operation(summary = "Удалить отзыв")
    @DeleteMapping("/api/reviews/{id}")
    public ResponseEntity<Void> deleteReview(@PathVariable Long id) {
        access.requireCanDeleteReview(id);
        reviewService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Отметить уведомление прочитанным")
    @PostMapping("/api/notifications/{id}/read")
    public NotificationResponse markNotificationRead(@PathVariable Long id) {
        access.requireNotificationOwner(id);
        return notificationService.markRead(id);
    }
}
