package ru.mephi.ozerov.learningplatform.dto.analytics;

import java.util.List;

public record QuizStatisticsResponse(
        Long quizId,
        String title,
        long attempts,
        long students,
        Double averagePercent,
        Double minPercent,
        Double maxPercent,
        Double passRatePercent,
        List<QuestionStatistics> questions) {

    /** Доля правильных ответов на вопрос помогает найти самые трудные вопросы. */
    public record QuestionStatistics(Long questionId, String text, long answers, long correctAnswers,
                                     double correctRatePercent) {
    }
}
