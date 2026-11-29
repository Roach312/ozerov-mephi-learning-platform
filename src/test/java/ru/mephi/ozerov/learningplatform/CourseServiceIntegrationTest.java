package ru.mephi.ozerov.learningplatform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.mephi.ozerov.learningplatform.dto.PageResponse;
import ru.mephi.ozerov.learningplatform.dto.assignment.SubmitAssignmentRequest;
import ru.mephi.ozerov.learningplatform.dto.content.CreateModuleRequest;
import ru.mephi.ozerov.learningplatform.dto.content.LessonRequest;
import ru.mephi.ozerov.learningplatform.dto.content.LessonResponse;
import ru.mephi.ozerov.learningplatform.dto.content.ModuleResponse;
import ru.mephi.ozerov.learningplatform.dto.content.UpdateModuleRequest;
import ru.mephi.ozerov.learningplatform.dto.course.CourseDetailsResponse;
import ru.mephi.ozerov.learningplatform.dto.course.CourseResponse;
import ru.mephi.ozerov.learningplatform.dto.course.CreateCourseRequest;
import ru.mephi.ozerov.learningplatform.dto.course.UpdateCourseRequest;
import ru.mephi.ozerov.learningplatform.dto.review.CreateReviewRequest;
import ru.mephi.ozerov.learningplatform.entity.Category;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.exception.BusinessRuleException;
import ru.mephi.ozerov.learningplatform.exception.ConflictException;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;
import ru.mephi.ozerov.learningplatform.service.CourseService;
import ru.mephi.ozerov.learningplatform.service.EnrollmentService;
import ru.mephi.ozerov.learningplatform.service.LessonService;
import ru.mephi.ozerov.learningplatform.service.ModuleService;
import ru.mephi.ozerov.learningplatform.service.ReviewService;
import ru.mephi.ozerov.learningplatform.service.SubmissionService;
import ru.mephi.ozerov.learningplatform.service.TagService;
import ru.mephi.ozerov.learningplatform.support.AbstractIntegrationTest;

@DisplayName("Управление курсами и их содержимым")
class CourseServiceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private CourseService courseService;

    @Autowired
    private ModuleService moduleService;

    @Autowired
    private LessonService lessonService;

    @Autowired
    private EnrollmentService enrollmentService;

    @Autowired
    private SubmissionService submissionService;

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private TagService tagService;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("курс создаётся одним запросом вместе с модулями, уроками и тегами")
    void createCourseWithStructure() {
        User teacher = data.teacher();
        Category category = data.category();
        tagService.resolve(List.of("Java"));

        CourseDetailsResponse created = courseService.create(new CreateCourseRequest(
                "Основы Hibernate", "ORM на практике", teacher.getId(), category.getId(), 24,
                LocalDate.of(2027, 2, 1), Set.of("java", "ORM"), List.of(
                        new CreateModuleRequest("Введение", null, null, List.of(
                                new LessonRequest("Что такое ORM", "Текст", null, null),
                                new LessonRequest("Настройка", "Текст", "https://video", null))),
                        new CreateModuleRequest("Связи", null, null, null))));

        assertThat(created.id()).isNotNull();
        assertThat(created.teacher().name()).isEqualTo(teacher.getName());
        assertThat(created.category().name()).isEqualTo(category.getName());
        assertThat(created.tags()).containsExactlyInAnyOrder("Java", "ORM");
        assertThat(created.modules()).extracting(CourseDetailsResponse.ModuleItem::orderIndex).containsExactly(1, 2);
        assertThat(created.modules().get(0).lessons()).extracting(CourseDetailsResponse.LessonItem::orderIndex)
                .containsExactly(1, 2);
        assertThat(count("tags")).as("существующий тег переиспользован без учёта регистра").isEqualTo(2);
    }

    @Test
    @DisplayName("курс может вести только преподаватель; несуществующая категория — 404")
    void createValidatesTeacherAndCategory() {
        User student = data.student();
        User teacher = data.teacher();

        assertThatThrownBy(() -> courseService.create(request("Курс", student.getId(), null)))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("не является преподавателем");
        assertThatThrownBy(() -> courseService.create(request("Курс", teacher.getId(), 999_999L)))
                .isInstanceOf(NotFoundException.class).hasMessageContaining("категория");
        assertThat(count("courses")).isZero();
    }

    @Test
    @DisplayName("детали курса: структура, число студентов и средняя оценка")
    void detailsIncludeEnrollmentsAndRating() {
        Course course = data.course(data.teacher(), 2, 2, 1);
        User alice = data.student();
        User bob = data.student();
        enrollmentService.enroll(course.getId(), alice.getId());
        enrollmentService.enroll(course.getId(), bob.getId());
        reviewService.create(course.getId(), new CreateReviewRequest(alice.getId(), 5, "Отлично"));
        reviewService.create(course.getId(), new CreateReviewRequest(bob.getId(), 4, null));

        CourseDetailsResponse details = courseService.getDetails(course.getId());

        assertThat(details.enrolledStudents()).isEqualTo(2);
        assertThat(details.averageRating()).isEqualTo(4.5);
        assertThat(details.modules()).hasSize(2);
        assertThatThrownBy(() -> courseService.getDetails(999_999L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("обновление меняет поля и преподавателя; tags = null оставляет теги, пустой набор — очищает")
    void updateCourse() {
        User teacher = data.teacher();
        User newTeacher = data.teacher();
        Long id = courseService.create(new CreateCourseRequest("Старое название", null, teacher.getId(), null,
                null, null, Set.of("Java", "Spring"), null)).id();

        CourseResponse updated = courseService.update(id, new UpdateCourseRequest(
                "Новое название", "Описание", newTeacher.getId(), null, 10, null, null));
        assertThat(updated.title()).isEqualTo("Новое название");
        assertThat(updated.teacher().id()).isEqualTo(newTeacher.getId());
        assertThat(updated.tags()).containsExactlyInAnyOrder("Java", "Spring");

        CourseResponse retagged = courseService.update(id, new UpdateCourseRequest(
                "Новое название", null, newTeacher.getId(), null, null, null, Set.of("Hibernate")));
        assertThat(retagged.tags()).containsExactly("Hibernate");
        assertThat(count("course_tags")).isEqualTo(1);
    }

    @Test
    @DisplayName("поиск каталога с пагинацией")
    void searchWithPagination() {
        User teacher = data.teacher();
        for (int i = 1; i <= 5; i++) {
            courseService.create(request("Java " + i, teacher.getId(), null));
        }
        courseService.create(request("Дизайн", teacher.getId(), null));

        PageResponse<CourseResponse> page = courseService.search("java", null, null, null,
                PageRequest.of(1, 2, Sort.by("title")));

        assertThat(page.totalElements()).isEqualTo(5);
        assertThat(page.totalPages()).isEqualTo(3);
        assertThat(page.content()).extracting(CourseResponse::title).containsExactly("Java 3", "Java 4");
    }

    @Test
    @DisplayName("стратегия удаления: курс без активности студентов удаляется со всем содержимым")
    void deleteCourseWithoutActivity() {
        Long id = courseService.create(new CreateCourseRequest("Черновик", null, data.teacher().getId(), null,
                null, null, Set.of("Java"), List.of(new CreateModuleRequest("Модуль", null, null,
                        List.of(new LessonRequest("Урок", null, null, null)))))).id();

        courseService.delete(id);

        assertThatThrownBy(() -> courseService.getDetails(id)).isInstanceOf(NotFoundException.class);
        assertThat(count("modules") + count("lessons") + count("course_tags")).isZero();
        assertThat(count("tags")).isEqualTo(1);
    }

    @Test
    @DisplayName("стратегия удаления: курс с записанными студентами, решениями или отзывами удалить нельзя (409)")
    void deleteCourseWithActivityIsForbidden() {
        Course course = data.course(data.teacher(), 1, 1, 1);
        User student = data.student();
        enrollmentService.enroll(course.getId(), student.getId());

        assertThatThrownBy(() -> courseService.delete(course.getId()))
                .isInstanceOf(ConflictException.class).hasMessageContaining("записаны студенты");

        Long assignmentId = course.getModules().get(0).getLessons().get(0).getAssignments().get(0).getId();
        submissionService.submit(assignmentId, new SubmitAssignmentRequest(student.getId(), "Решение"));
        enrollmentService.unenroll(course.getId(), student.getId());

        assertThatThrownBy(() -> courseService.delete(course.getId()))
                .isInstanceOf(ConflictException.class).hasMessageContaining("решения заданий");
        assertThat(count("courses")).isEqualTo(1);
    }

    @Test
    @DisplayName("модули: добавление в конец, обновление, список по курсу, удаление с уроками")
    void manageModules() {
        Course course = data.course(data.teacher(), 2, 1, 0);

        ModuleResponse added = moduleService.addModule(course.getId(), new CreateModuleRequest("Третий", null, null,
                List.of(new LessonRequest("Урок 3.1", null, null, null))));
        assertThat(added.orderIndex()).isEqualTo(3);
        assertThat(added.lessons()).hasSize(1);

        moduleService.update(added.id(), new UpdateModuleRequest("Заключение", "Итоги курса", 3));
        assertThat(moduleService.findByCourse(course.getId())).extracting(ModuleResponse::title)
                .containsExactly("Модуль 1", "Модуль 2", "Заключение");

        moduleService.delete(added.id());
        assertThat(moduleService.findByCourse(course.getId())).hasSize(2);
        assertThat(count("lessons")).isEqualTo(2);
    }

    @Test
    @DisplayName("уроки: добавление, изменение, удаление; урок с решениями удалить нельзя")
    void manageLessons() {
        Course course = data.course(data.teacher(), 1, 1, 1);
        Long moduleId = course.getModules().get(0).getId();
        Long lessonWithAssignment = course.getModules().get(0).getLessons().get(0).getId();
        Long assignmentId = course.getModules().get(0).getLessons().get(0).getAssignments().get(0).getId();
        User student = data.student();
        enrollmentService.enroll(course.getId(), student.getId());
        submissionService.submit(assignmentId, new SubmitAssignmentRequest(student.getId(), "Решение"));

        LessonResponse lesson = lessonService.addLesson(moduleId, new LessonRequest("Новый урок", "Текст", null, null));
        assertThat(lesson.orderIndex()).isEqualTo(2);
        lessonService.update(lesson.id(), new LessonRequest("Переименован", "Текст", "https://v", 2));
        assertThat(lessonService.get(lesson.id()).title()).isEqualTo("Переименован");

        lessonService.delete(lesson.id());
        assertThatThrownBy(() -> lessonService.delete(lessonWithAssignment)).isInstanceOf(ConflictException.class);
        assertThat(lessonService.findByModule(moduleId)).extracting(LessonResponse::id)
                .containsExactly(lessonWithAssignment);
    }

    @Test
    @DisplayName("удаление тега убирает его из всех курсов")
    void deleteTagDetachesItFromCourses() {
        User teacher = data.teacher();
        courseService.create(new CreateCourseRequest("A", null, teacher.getId(), null, null, null, Set.of("Java"), null));
        courseService.create(new CreateCourseRequest("B", null, teacher.getId(), null, null, null, Set.of("Java"), null));
        Long tagId = tagService.findAll().get(0).id();

        tagService.delete(tagId);

        assertThat(count("tags") + count("course_tags")).isZero();
        assertThat(count("courses")).isEqualTo(2);
    }

    private static CreateCourseRequest request(String title, Long teacherId, Long categoryId) {
        return new CreateCourseRequest(title, null, teacherId, categoryId, null, null, null, null);
    }

    private long count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Long.class);
    }
}
