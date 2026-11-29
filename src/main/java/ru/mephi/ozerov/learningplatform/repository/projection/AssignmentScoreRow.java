package ru.mephi.ozerov.learningplatform.repository.projection;

/** Сводка решений студента по заданиям одного курса; проценты считаются от maxScore задания. */
public record AssignmentScoreRow(
        Long courseId,
        Long studentId,
        Long submitted,
        Long graded,
        Double gradedPercentSum) {
}
