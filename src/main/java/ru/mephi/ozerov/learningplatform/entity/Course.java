package ru.mephi.ozerov.learningplatform.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.Hibernate;
import org.hibernate.annotations.CreationTimestamp;

/**
 * Учебный курс — корень агрегата «курс → модули → уроки → задания».
 *
 * <p>Модули удаляются вместе с курсом (cascade ALL + orphanRemoval). Записи студентов
 * и отзывы каскадом не удаляются: курс с активностью студентов удалить нельзя.
 */
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "courses", indexes = {
        @Index(name = "idx_courses_teacher", columnList = "teacher_id"),
        @Index(name = "idx_courses_category", columnList = "category_id")
})
public class Course extends BaseEntity {

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private User teacher;

    private Integer durationHours;

    private LocalDate startDate;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "course", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    private List<CourseModule> modules = new ArrayList<>();

    @OneToMany(mappedBy = "course", fetch = FetchType.LAZY)
    private List<Enrollment> enrollments = new ArrayList<>();

    @OneToMany(mappedBy = "course", fetch = FetchType.LAZY)
    private List<CourseReview> reviews = new ArrayList<>();

    /** Каскада нет намеренно: удаление курса не должно удалять общие теги. */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "course_tags",
            joinColumns = @JoinColumn(name = "course_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"))
    private Set<Tag> tags = new HashSet<>();

    public Course(String title, String description, User teacher, Category category) {
        this.title = title;
        this.description = description;
        this.teacher = teacher;
        this.category = category;
    }

    public void addModule(CourseModule module) {
        modules.add(module);
        module.setCourse(this);
    }

    public void removeModule(CourseModule module) {
        modules.remove(module);
        module.setCourse(null);
    }

    /**
     * Обратная сторона (Tag.courses) обновляется, только если уже загружена:
     * иначе Hibernate пришлось бы поднять из БД все курсы с этим тегом.
     */
    public void addTag(Tag tag) {
        tags.add(tag);
        if (Hibernate.isInitialized(tag.getCourses())) {
            tag.getCourses().add(this);
        }
    }

    public void removeTag(Tag tag) {
        tags.remove(tag);
        if (Hibernate.isInitialized(tag.getCourses())) {
            tag.getCourses().remove(this);
        }
    }

    public void clearTags() {
        for (Tag tag : new ArrayList<>(tags)) {
            removeTag(tag);
        }
    }
}
