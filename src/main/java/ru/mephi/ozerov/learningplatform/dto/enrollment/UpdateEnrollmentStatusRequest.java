package ru.mephi.ozerov.learningplatform.dto.enrollment;

import jakarta.validation.constraints.NotNull;
import ru.mephi.ozerov.learningplatform.entity.EnrollmentStatus;

public record UpdateEnrollmentStatusRequest(@NotNull EnrollmentStatus status) {
}
