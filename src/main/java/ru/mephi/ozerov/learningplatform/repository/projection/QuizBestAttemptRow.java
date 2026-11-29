package ru.mephi.ozerov.learningplatform.repository.projection;

/** Лучшая попытка студента по одному тесту. */
public record QuizBestAttemptRow(
        Long courseId,
        Long studentId,
        Long quizId,
        Double bestPercent,
        Long passedAttempts) {

    public boolean passed() {
        return passedAttempts != null && passedAttempts > 0;
    }
}
