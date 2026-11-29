package ru.mephi.ozerov.learningplatform.repository.projection;

public record QuizStatsRow(
        Long attempts,
        Long students,
        Double averagePercent,
        Double minPercent,
        Double maxPercent,
        Long passedAttempts) {
}
