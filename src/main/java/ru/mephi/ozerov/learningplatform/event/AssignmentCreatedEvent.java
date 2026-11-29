package ru.mephi.ozerov.learningplatform.event;

public record AssignmentCreatedEvent(Long courseId, String courseTitle, String assignmentTitle) {
}
