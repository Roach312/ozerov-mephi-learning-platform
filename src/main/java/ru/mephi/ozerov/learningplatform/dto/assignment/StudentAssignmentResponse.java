package ru.mephi.ozerov.learningplatform.dto.assignment;

import java.time.LocalDateTime;
import ru.mephi.ozerov.learningplatform.entity.Assignment;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.Lesson;
import ru.mephi.ozerov.learningplatform.entity.Submission;
import ru.mephi.ozerov.learningplatform.entity.SubmissionStatus;

/** Задание глазами студента: где оно находится и что с его решением. */
public record StudentAssignmentResponse(
        Long assignmentId,
        String title,
        LocalDateTime dueDate,
        int maxScore,
        Long courseId,
        String courseTitle,
        Long lessonId,
        String lessonTitle,
        Long submissionId,
        SubmissionStatus submissionStatus,
        Integer score) {

    public static StudentAssignmentResponse from(Assignment assignment, Submission submission) {
        Lesson lesson = assignment.getLesson();
        Course course = lesson.getModule().getCourse();
        return new StudentAssignmentResponse(assignment.getId(), assignment.getTitle(), assignment.getDueDate(),
                assignment.getMaxScore(), course.getId(), course.getTitle(), lesson.getId(), lesson.getTitle(),
                submission == null ? null : submission.getId(),
                submission == null ? null : submission.getStatus(),
                submission == null ? null : submission.getScore());
    }
}
