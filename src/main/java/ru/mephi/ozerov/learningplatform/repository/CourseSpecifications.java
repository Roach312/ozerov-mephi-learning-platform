package ru.mephi.ozerov.learningplatform.repository;

import jakarta.persistence.criteria.Join;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.Tag;

/** Динамические фильтры каталога курсов (Criteria API через Spring Data Specifications). */
public final class CourseSpecifications {

    private CourseSpecifications() {
    }

    public static Specification<Course> matching(String text, Long categoryId, Long teacherId, String tag) {
        List<Specification<Course>> filters = new ArrayList<>();
        if (StringUtils.hasText(text)) {
            filters.add(titleOrDescriptionContains(text.trim()));
        }
        if (categoryId != null) {
            filters.add((root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId));
        }
        if (teacherId != null) {
            filters.add((root, query, cb) -> cb.equal(root.get("teacher").get("id"), teacherId));
        }
        if (StringUtils.hasText(tag)) {
            filters.add(hasTag(tag.trim()));
        }
        return Specification.allOf(filters);
    }

    private static Specification<Course> titleOrDescriptionContains(String text) {
        String pattern = "%" + text.toLowerCase() + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("title")), pattern),
                cb.like(cb.lower(root.get("description")), pattern));
    }

    /** Имя тега уникально, поэтому JOIN даёт не более одной строки на курс и не ломает пагинацию. */
    private static Specification<Course> hasTag(String tagName) {
        return (root, query, cb) -> {
            Join<Course, Tag> tags = root.join("tags");
            return cb.equal(cb.lower(tags.get("name")), tagName.toLowerCase());
        };
    }
}
