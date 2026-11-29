package ru.mephi.ozerov.learningplatform.dto.quiz;

import java.time.LocalDateTime;
import ru.mephi.ozerov.learningplatform.dto.user.UserRef;
import ru.mephi.ozerov.learningplatform.entity.QuizSubmission;

public record QuizResultResponse(
        Long id,
        Long quizId,
        String quizTitle,
        UserRef student,
        int score,
        int maxScore,
        double percentage,
        boolean passed,
        LocalDateTime takenAt) {

    public static QuizResultResponse from(QuizSubmission submission) {
        return new QuizResultResponse(submission.getId(), submission.getQuiz().getId(),
                submission.getQuiz().getTitle(), UserRef.from(submission.getStudent()), submission.getScore(),
                submission.getMaxScore(), Math.round(submission.getPercentage() * 10) / 10.0,
                submission.isPassed(), submission.getTakenAt());
    }
}
