package ru.mephi.ozerov.learningplatform.dto.quiz;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/** passingScore — порог прохождения в процентах (по умолчанию 60). */
public record CreateQuizRequest(
        @NotBlank @Size(max = 200) String title,
        String description,
        @Positive Integer timeLimitMinutes,
        @Min(0) @Max(100) Integer passingScore,
        List<@Valid QuestionRequest> questions) {
}
