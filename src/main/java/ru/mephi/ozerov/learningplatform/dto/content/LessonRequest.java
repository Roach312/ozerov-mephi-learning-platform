package ru.mephi.ozerov.learningplatform.dto.content;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Если orderIndex не задан, урок добавляется в конец модуля. */
public record LessonRequest(
        @NotBlank @Size(max = 200) String title,
        String content,
        @Size(max = 500) String videoUrl,
        @Positive Integer orderIndex) {
}
