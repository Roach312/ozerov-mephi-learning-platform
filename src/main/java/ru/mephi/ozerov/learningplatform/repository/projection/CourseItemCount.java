package ru.mephi.ozerov.learningplatform.repository.projection;

/** Количество элементов (заданий, тестов) в курсе. */
public record CourseItemCount(Long courseId, Long count) {
}
