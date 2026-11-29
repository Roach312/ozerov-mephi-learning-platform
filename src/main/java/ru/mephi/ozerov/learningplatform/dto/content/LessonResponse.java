package ru.mephi.ozerov.learningplatform.dto.content;

import ru.mephi.ozerov.learningplatform.entity.Lesson;

public record LessonResponse(
        Long id,
        Long moduleId,
        String title,
        String content,
        String videoUrl,
        int orderIndex) {

    public static LessonResponse from(Lesson lesson) {
        return new LessonResponse(lesson.getId(), lesson.getModule().getId(), lesson.getTitle(),
                lesson.getContent(), lesson.getVideoUrl(), lesson.getOrderIndex());
    }
}
