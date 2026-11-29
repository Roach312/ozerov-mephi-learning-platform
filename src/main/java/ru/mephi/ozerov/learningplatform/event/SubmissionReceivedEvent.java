package ru.mephi.ozerov.learningplatform.event;

public record SubmissionReceivedEvent(Long teacherId, String studentName, String assignmentTitle) {
}
