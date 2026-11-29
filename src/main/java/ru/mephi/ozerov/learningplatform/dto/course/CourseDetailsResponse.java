package ru.mephi.ozerov.learningplatform.dto.course;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import ru.mephi.ozerov.learningplatform.dto.catalog.CategoryResponse;
import ru.mephi.ozerov.learningplatform.dto.user.UserRef;
import ru.mephi.ozerov.learningplatform.entity.Assignment;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.CourseModule;
import ru.mephi.ozerov.learningplatform.entity.Lesson;
import ru.mephi.ozerov.learningplatform.entity.Quiz;

/** Курс с полной структурой: модули → уроки → задания и тест модуля. */
public record CourseDetailsResponse(
        Long id,
        String title,
        String description,
        CategoryResponse category,
        UserRef teacher,
        Integer durationHours,
        LocalDate startDate,
        LocalDateTime createdAt,
        List<String> tags,
        long enrolledStudents,
        Double averageRating,
        List<ModuleItem> modules) {

    public record ModuleItem(Long id, String title, String description, int orderIndex,
                             List<LessonItem> lessons, QuizItem quiz) {

        static ModuleItem from(CourseModule module) {
            List<LessonItem> lessons = module.getLessons().stream()
                    .sorted(Comparator.comparingInt(Lesson::getOrderIndex))
                    .map(LessonItem::from)
                    .toList();
            return new ModuleItem(module.getId(), module.getTitle(), module.getDescription(),
                    module.getOrderIndex(), lessons, QuizItem.from(module.getQuiz()));
        }
    }

    public record LessonItem(Long id, String title, String content, String videoUrl, int orderIndex,
                             List<AssignmentItem> assignments) {

        static LessonItem from(Lesson lesson) {
            return new LessonItem(lesson.getId(), lesson.getTitle(), lesson.getContent(), lesson.getVideoUrl(),
                    lesson.getOrderIndex(), lesson.getAssignments().stream().map(AssignmentItem::from).toList());
        }
    }

    public record AssignmentItem(Long id, String title, LocalDateTime dueDate, int maxScore) {

        static AssignmentItem from(Assignment assignment) {
            return new AssignmentItem(assignment.getId(), assignment.getTitle(), assignment.getDueDate(),
                    assignment.getMaxScore());
        }
    }

    public record QuizItem(Long id, String title, Integer timeLimitMinutes, int passingScore) {

        static QuizItem from(Quiz quiz) {
            return quiz == null ? null
                    : new QuizItem(quiz.getId(), quiz.getTitle(), quiz.getTimeLimitMinutes(), quiz.getPassingScore());
        }
    }

    /**
     * Собирает ответ из уже загруженного графа объектов. Вызывать внутри транзакции:
     * обращение к ленивым коллекциям вне сессии закончится LazyInitializationException.
     */
    public static CourseDetailsResponse from(Course course, List<CourseModule> modules,
                                             long enrolledStudents, Double averageRating) {
        List<ModuleItem> moduleItems = modules.stream()
                .sorted(Comparator.comparingInt(CourseModule::getOrderIndex))
                .map(ModuleItem::from)
                .toList();
        return new CourseDetailsResponse(course.getId(), course.getTitle(), course.getDescription(),
                CategoryResponse.from(course.getCategory()), UserRef.from(course.getTeacher()),
                course.getDurationHours(), course.getStartDate(), course.getCreatedAt(),
                CourseResponse.tagNames(course), enrolledStudents, averageRating, moduleItems);
    }
}
