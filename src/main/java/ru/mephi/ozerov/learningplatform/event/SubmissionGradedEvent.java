package ru.mephi.ozerov.learningplatform.event;

public record SubmissionGradedEvent(Long studentId, String assignmentTitle, int score, int maxScore) {
}
