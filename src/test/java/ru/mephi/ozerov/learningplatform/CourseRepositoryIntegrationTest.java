package ru.mephi.ozerov.learningplatform;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.mephi.ozerov.learningplatform.entity.AnswerOption;
import ru.mephi.ozerov.learningplatform.entity.Category;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.CourseModule;
import ru.mephi.ozerov.learningplatform.entity.Lesson;
import ru.mephi.ozerov.learningplatform.entity.Question;
import ru.mephi.ozerov.learningplatform.entity.QuestionType;
import ru.mephi.ozerov.learningplatform.entity.Quiz;
import ru.mephi.ozerov.learningplatform.entity.Tag;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.repository.CourseRepository;
import ru.mephi.ozerov.learningplatform.repository.CourseSpecifications;
import ru.mephi.ozerov.learningplatform.repository.LessonRepository;
import ru.mephi.ozerov.learningplatform.repository.TagRepository;
import ru.mephi.ozerov.learningplatform.repository.UserRepository;
import ru.mephi.ozerov.learningplatform.support.AbstractIntegrationTest;

/** CRUD курса и его содержимого напрямую через репозитории: каскады, orphanRemoval, many-to-many. */
@DisplayName("CRUD курсов: каскады, orphanRemoval, many-to-many, поиск")
class CourseRepositoryIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private LessonRepository lessonRepository;

    @Autowired
    private TagRepository tagRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("create: один save() курса каскадно сохраняет модули, уроки и задания")
    void saveCascadesToWholeContentTree() {
        Course course = data.course(data.teacher(), 2, 3, 2);

        assertThat(course.getId()).isNotNull();
        assertThat(course.getModules()).allSatisfy(module -> assertThat(module.getId()).isNotNull());
        assertThat(count("modules")).isEqualTo(2);
        assertThat(count("lessons")).isEqualTo(6);
        assertThat(count("assignments")).isEqualTo(12);
    }

    @Test
    @DisplayName("create: тест модуля с вопросами и вариантами сохраняется каскадом от модуля")
    void quizIsPersistedThroughModuleCascade() {
        Long courseId = data.course(data.teacher(), 1, 0, 0).getId();

        transactionTemplate.executeWithoutResult(status -> {
            CourseModule module = courseRepository.findWithModulesById(courseId).orElseThrow().getModules().get(0);
            module.setQuiz(quiz("Тест", 2));
        });

        assertThat(count("quizzes")).isEqualTo(1);
        assertThat(count("questions")).isEqualTo(2);
        assertThat(count("answer_options")).isEqualTo(4);
    }

    @Test
    @DisplayName("read: курс с модулями в порядке orderIndex, связи ссылаются на нужные строки")
    void readsCourseWithOrderedModules() {
        User teacher = data.teacher();
        Course saved = data.course(teacher, 3, 1, 0);

        Course loaded = courseRepository.findWithModulesById(saved.getId()).orElseThrow();

        assertThat(loaded.getTitle()).isEqualTo(saved.getTitle());
        assertThat(loaded.getTeacher().getId()).isEqualTo(teacher.getId());
        assertThat(loaded.getModules()).extracting(CourseModule::getOrderIndex).containsExactly(1, 2, 3);
        assertThat(lessonRepository.findByModuleIdOrderByOrderIndexAsc(loaded.getModules().get(0).getId()))
                .extracting(Lesson::getTitle).containsExactly("Урок 1.1");
    }

    @Test
    @DisplayName("update: изменения управляемой сущности сохраняются dirty checking-ом без явного save()")
    void updatesThroughDirtyChecking() {
        Long courseId = data.course(data.teacher(), 0, 0, 0).getId();
        User newTeacher = data.teacher();
        Category category = data.category();

        transactionTemplate.executeWithoutResult(status -> {
            Course course = courseRepository.findById(courseId).orElseThrow();
            course.setDescription("Обновлённое описание");
            course.setDurationHours(42);
            course.setTeacher(userRepository.getReferenceById(newTeacher.getId()));
            course.setCategory(category);
        });

        Course reloaded = courseRepository.findDetailedById(courseId).orElseThrow();
        assertThat(reloaded.getDescription()).isEqualTo("Обновлённое описание");
        assertThat(reloaded.getDurationHours()).isEqualTo(42);
        assertThat(reloaded.getTeacher().getName()).isEqualTo(newTeacher.getName());
        assertThat(reloaded.getCategory().getName()).isEqualTo(category.getName());
    }

    @Test
    @DisplayName("orphanRemoval: модуль, убранный из коллекции курса, удаляется вместе с уроками и заданиями")
    void orphanRemovalDeletesDetachedModule() {
        Long courseId = data.course(data.teacher(), 2, 2, 1).getId();

        transactionTemplate.executeWithoutResult(status -> {
            Course course = courseRepository.findWithModulesById(courseId).orElseThrow();
            course.removeModule(course.getModules().get(0));
        });

        assertThat(count("modules")).isEqualTo(1);
        assertThat(count("lessons")).isEqualTo(2);
        assertThat(count("assignments")).isEqualTo(2);
    }

    @Test
    @DisplayName("delete: удаление курса удаляет всё содержимое, но не теги и не преподавателя")
    void deleteCascadesContentButKeepsSharedEntities() {
        User teacher = data.teacher();
        Long courseId = data.course(teacher, 2, 2, 1).getId();
        transactionTemplate.executeWithoutResult(status -> {
            Course course = courseRepository.findWithModulesById(courseId).orElseThrow();
            course.addTag(tagRepository.save(new Tag("Java")));
            course.getModules().get(0).setQuiz(quiz("Тест", 1));
        });
        assertThat(count("course_tags")).isEqualTo(1);

        courseRepository.deleteById(courseId);

        assertThat(courseRepository.existsById(courseId)).isFalse();
        assertThat(List.of("modules", "lessons", "assignments", "quizzes", "questions", "answer_options", "course_tags"))
                .allSatisfy(table -> assertThat(count(table)).as(table).isZero());
        assertThat(tagRepository.findByNameIgnoreCase("java")).isPresent();
        assertThat(userRepository.existsById(teacher.getId())).isTrue();
    }

    @Test
    @DisplayName("many-to-many: курс ↔ тег хранится в course_tags и читается с обеих сторон")
    void tagsAreLinkedThroughJoinTable() {
        Course hibernate = data.course(data.teacher(), 0, 0, 0);
        Course spring = data.course(data.teacher(), 0, 0, 0);

        transactionTemplate.executeWithoutResult(status -> {
            Tag java = tagRepository.save(new Tag("Java"));
            Tag orm = tagRepository.save(new Tag("ORM"));
            Course first = courseRepository.findById(hibernate.getId()).orElseThrow();
            first.addTag(java);
            first.addTag(orm);
            courseRepository.findById(spring.getId()).orElseThrow().addTag(java);
        });

        assertThat(count("course_tags")).isEqualTo(3);
        List<String> javaCourses = transactionTemplate.execute(status -> tagRepository.findByNameIgnoreCase("java")
                .orElseThrow().getCourses().stream().map(Course::getTitle).toList());
        assertThat(javaCourses).containsExactlyInAnyOrder(hibernate.getTitle(), spring.getTitle());

        transactionTemplate.executeWithoutResult(status -> {
            Course first = courseRepository.findDetailedById(hibernate.getId()).orElseThrow();
            first.removeTag(first.getTags().stream().filter(t -> t.getName().equals("ORM")).findFirst().orElseThrow());
        });
        assertThat(count("course_tags")).isEqualTo(2);
        assertThat(tagRepository.count()).isEqualTo(2);
    }

    @Test
    @DisplayName("поиск по Specification: текст, категория, преподаватель и тег комбинируются через AND")
    void specificationSearchCombinesFilters() {
        User teacher = data.teacher();
        Category programming = data.category();
        courseWith("Java для начинающих", teacher, programming, "Java");
        courseWith("Продвинутая Java", data.teacher(), programming, "Java");
        courseWith("Основы дизайна", teacher, data.category(), "UX");
        PageRequest page = PageRequest.of(0, 10, Sort.by("title"));

        assertThat(titles(courseRepository.findAll(CourseSpecifications.matching("java", null, null, null), page)))
                .containsExactly("Java для начинающих", "Продвинутая Java");
        assertThat(titles(courseRepository.findAll(
                CourseSpecifications.matching("JAVA", programming.getId(), teacher.getId(), "java"), page)))
                .containsExactly("Java для начинающих");
        assertThat(courseRepository.findAll(CourseSpecifications.matching(null, null, null, "ux"), page)
                .getTotalElements()).isEqualTo(1);
        assertThat(courseRepository.findAll(CourseSpecifications.matching(null, null, null, null), page)
                .getTotalElements()).isEqualTo(3);
    }

    private void courseWith(String title, User teacher, Category category, String tagName) {
        transactionTemplate.executeWithoutResult(status -> {
            Course course = new Course(title, "Описание", teacher, category);
            course.addTag(tagRepository.findByNameIgnoreCase(tagName).orElseGet(() -> tagRepository.save(new Tag(tagName))));
            courseRepository.save(course);
        });
    }

    private static List<String> titles(Page<Course> page) {
        return page.map(Course::getTitle).getContent();
    }

    private static Quiz quiz(String title, int questions) {
        Quiz quiz = new Quiz(title, null, 10, 60);
        for (int i = 1; i <= questions; i++) {
            Question question = new Question("Вопрос " + i, QuestionType.SINGLE_CHOICE);
            question.addOption(new AnswerOption("Верно", true));
            question.addOption(new AnswerOption("Неверно", false));
            quiz.addQuestion(question);
        }
        return quiz;
    }

    private long count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Long.class);
    }
}
