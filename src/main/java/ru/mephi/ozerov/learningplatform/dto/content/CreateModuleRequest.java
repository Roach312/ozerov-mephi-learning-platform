package ru.mephi.ozerov.learningplatform.dto.content;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Если orderIndex не задан, модуль добавляется в конец курса. */
public record CreateModuleRequest(
        @NotBlank @Size(max = 200) String title,
        String description,
        @Positive Integer orderIndex,
        List<@Valid LessonRequest> lessons) {
}
