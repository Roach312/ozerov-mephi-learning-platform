package ru.mephi.ozerov.learningplatform.dto.course;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.Set;

/** Полное обновление курса. Если tags = null, теги не меняются. */
public record UpdateCourseRequest(
        @NotBlank @Size(max = 200) String title,
        String description,
        @NotNull Long teacherId,
        Long categoryId,
        @Positive Integer durationHours,
        LocalDate startDate,
        Set<@NotBlank @Size(max = 50) String> tags) {
}
