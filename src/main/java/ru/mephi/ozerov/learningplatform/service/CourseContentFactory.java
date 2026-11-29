package ru.mephi.ozerov.learningplatform.service;

import java.util.List;
import ru.mephi.ozerov.learningplatform.dto.content.CreateModuleRequest;
import ru.mephi.ozerov.learningplatform.dto.content.LessonRequest;
import ru.mephi.ozerov.learningplatform.entity.CourseModule;
import ru.mephi.ozerov.learningplatform.entity.Lesson;

/** Построение модулей и уроков из запросов; используется и при создании курса, и при дополнении. */
final class CourseContentFactory {

    private CourseContentFactory() {
    }

    static CourseModule module(CreateModuleRequest request, int defaultOrder) {
        int order = request.orderIndex() != null ? request.orderIndex() : defaultOrder;
        CourseModule module = new CourseModule(request.title().trim(), request.description(), order);
        List<LessonRequest> lessons = request.lessons() == null ? List.of() : request.lessons();
        for (int i = 0; i < lessons.size(); i++) {
            module.addLesson(lesson(lessons.get(i), i + 1));
        }
        return module;
    }

    static Lesson lesson(LessonRequest request, int defaultOrder) {
        int order = request.orderIndex() != null ? request.orderIndex() : defaultOrder;
        return new Lesson(request.title().trim(), request.content(), request.videoUrl(), order);
    }
}
