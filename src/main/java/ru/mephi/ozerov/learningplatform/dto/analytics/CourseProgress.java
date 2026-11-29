package ru.mephi.ozerov.learningplatform.dto.analytics;

/**
 * Успеваемость студента в одном курсе.
 *
 * <p>courseScorePercent — «журнальный» итог: каждое задание и каждый тест курса весят одинаково,
 * за задание берётся процент от maxScore (только проверенные), за тест — лучшая попытка;
 * несданные и непроверенные элементы считаются как 0.
 */
public record CourseProgress(
        int assignmentsTotal,
        long assignmentsSubmitted,
        long assignmentsGraded,
        Double averageAssignmentPercent,
        int quizzesTotal,
        int quizzesTaken,
        int quizzesPassed,
        Double averageQuizPercent,
        double courseScorePercent) {
}
