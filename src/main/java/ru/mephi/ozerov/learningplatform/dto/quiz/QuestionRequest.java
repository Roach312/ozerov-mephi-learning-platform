package ru.mephi.ozerov.learningplatform.dto.quiz;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import ru.mephi.ozerov.learningplatform.entity.QuestionType;

public record QuestionRequest(
        @NotBlank @Size(max = 1000) String text,
        @NotNull QuestionType type,
        @NotNull @Size(min = 2, max = 10) List<@Valid AnswerOptionRequest> options) {
}
