package ru.mephi.ozerov.learningplatform.dto.assignment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

/** Если maxScore не задан, используется 100. */
public record AssignmentRequest(
        @NotBlank @Size(max = 200) String title,
        String description,
        LocalDateTime dueDate,
        @Positive Integer maxScore) {
}
