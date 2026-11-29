package ru.mephi.ozerov.learningplatform.dto.course;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import ru.mephi.ozerov.learningplatform.dto.catalog.CategoryResponse;
import ru.mephi.ozerov.learningplatform.dto.user.UserRef;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.Tag;

/** Карточка курса для каталога (без структуры модулей). */
public record CourseResponse(
        Long id,
        String title,
        String description,
        CategoryResponse category,
        UserRef teacher,
        Integer durationHours,
        LocalDate startDate,
        LocalDateTime createdAt,
        List<String> tags) {

    public static CourseResponse from(Course course) {
        return new CourseResponse(course.getId(), course.getTitle(), course.getDescription(),
                CategoryResponse.from(course.getCategory()), UserRef.from(course.getTeacher()),
                course.getDurationHours(), course.getStartDate(), course.getCreatedAt(), tagNames(course));
    }

    static List<String> tagNames(Course course) {
        return course.getTags().stream().map(Tag::getName).sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }
}
