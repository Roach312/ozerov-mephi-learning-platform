package ru.mephi.ozerov.learningplatform.dto.assignment;

import java.time.LocalDateTime;
import ru.mephi.ozerov.learningplatform.dto.user.UserRef;
import ru.mephi.ozerov.learningplatform.entity.Submission;
import ru.mephi.ozerov.learningplatform.entity.SubmissionStatus;

public record SubmissionResponse(
        Long id,
        Long assignmentId,
        String assignmentTitle,
        int maxScore,
        UserRef student,
        String content,
        LocalDateTime submittedAt,
        boolean late,
        SubmissionStatus status,
        Integer score,
        String feedback,
        LocalDateTime gradedAt) {

    public static SubmissionResponse from(Submission submission) {
        return new SubmissionResponse(submission.getId(), submission.getAssignment().getId(),
                submission.getAssignment().getTitle(), submission.getAssignment().getMaxScore(),
                UserRef.from(submission.getStudent()), submission.getContent(), submission.getSubmittedAt(),
                submission.isLate(), submission.getStatus(), submission.getScore(), submission.getFeedback(),
                submission.getGradedAt());
    }
}
