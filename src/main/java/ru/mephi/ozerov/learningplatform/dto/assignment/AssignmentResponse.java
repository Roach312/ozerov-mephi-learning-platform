package ru.mephi.ozerov.learningplatform.dto.assignment;

import java.time.LocalDateTime;
import ru.mephi.ozerov.learningplatform.entity.Assignment;

public record AssignmentResponse(
        Long id,
        Long lessonId,
        String title,
        String description,
        LocalDateTime dueDate,
        int maxScore) {

    public static AssignmentResponse from(Assignment assignment) {
        return new AssignmentResponse(assignment.getId(), assignment.getLesson().getId(), assignment.getTitle(),
                assignment.getDescription(), assignment.getDueDate(), assignment.getMaxScore());
    }
}
