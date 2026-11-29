package ru.mephi.ozerov.learningplatform.dto.content;

import java.util.Comparator;
import java.util.List;
import ru.mephi.ozerov.learningplatform.entity.CourseModule;
import ru.mephi.ozerov.learningplatform.entity.Lesson;

public record ModuleResponse(
        Long id,
        Long courseId,
        String title,
        String description,
        int orderIndex,
        List<LessonResponse> lessons,
        Long quizId) {

    public static ModuleResponse from(CourseModule module) {
        List<LessonResponse> lessons = module.getLessons().stream()
                .sorted(Comparator.comparingInt(Lesson::getOrderIndex))
                .map(LessonResponse::from)
                .toList();
        Long quizId = module.getQuiz() == null ? null : module.getQuiz().getId();
        return new ModuleResponse(module.getId(), module.getCourse().getId(), module.getTitle(),
                module.getDescription(), module.getOrderIndex(), lessons, quizId);
    }
}
