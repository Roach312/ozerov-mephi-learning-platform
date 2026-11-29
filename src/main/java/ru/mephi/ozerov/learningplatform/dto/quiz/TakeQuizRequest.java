package ru.mephi.ozerov.learningplatform.dto.quiz;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * Ответы студента: id вопроса → id выбранных вариантов.
 * Пример: {"studentId": 3, "answers": {"10": [41], "11": [44, 45]}}.
 */
public record TakeQuizRequest(
        @NotNull Long studentId,
        @NotNull Map<Long, List<Long>> answers) {
}
