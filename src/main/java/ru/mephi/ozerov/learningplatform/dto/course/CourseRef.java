package ru.mephi.ozerov.learningplatform.dto.course;

import ru.mephi.ozerov.learningplatform.entity.Course;

/** Краткая ссылка на курс внутри других ответов. */
public record CourseRef(Long id, String title) {

    public static CourseRef from(Course course) {
        return new CourseRef(course.getId(), course.getTitle());
    }
}
