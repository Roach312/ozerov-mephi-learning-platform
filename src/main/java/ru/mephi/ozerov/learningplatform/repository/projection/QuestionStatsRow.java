package ru.mephi.ozerov.learningplatform.repository.projection;

public record QuestionStatsRow(Long questionId, String text, Long answers, Long correctAnswers) {
}
