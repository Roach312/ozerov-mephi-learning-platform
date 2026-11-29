package ru.mephi.ozerov.learningplatform.demo;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.ozerov.learningplatform.dto.assignment.AssignmentRequest;
import ru.mephi.ozerov.learningplatform.dto.assignment.GradeSubmissionRequest;
import ru.mephi.ozerov.learningplatform.dto.assignment.SubmitAssignmentRequest;
import ru.mephi.ozerov.learningplatform.dto.catalog.CategoryRequest;
import ru.mephi.ozerov.learningplatform.dto.content.CreateModuleRequest;
import ru.mephi.ozerov.learningplatform.dto.content.LessonRequest;
import ru.mephi.ozerov.learningplatform.dto.course.CourseDetailsResponse;
import ru.mephi.ozerov.learningplatform.dto.course.CreateCourseRequest;
import ru.mephi.ozerov.learningplatform.dto.quiz.AnswerOptionRequest;
import ru.mephi.ozerov.learningplatform.dto.quiz.CreateQuizRequest;
import ru.mephi.ozerov.learningplatform.dto.quiz.QuestionRequest;
import ru.mephi.ozerov.learningplatform.dto.quiz.QuizResponse;
import ru.mephi.ozerov.learningplatform.dto.quiz.TakeQuizRequest;
import ru.mephi.ozerov.learningplatform.dto.review.CreateReviewRequest;
import ru.mephi.ozerov.learningplatform.dto.user.CreateUserRequest;
import ru.mephi.ozerov.learningplatform.dto.user.ProfileRequest;
import ru.mephi.ozerov.learningplatform.entity.QuestionType;
import ru.mephi.ozerov.learningplatform.entity.Role;
import ru.mephi.ozerov.learningplatform.repository.UserRepository;
import ru.mephi.ozerov.learningplatform.service.AssignmentService;
import ru.mephi.ozerov.learningplatform.service.CategoryService;
import ru.mephi.ozerov.learningplatform.service.CourseService;
import ru.mephi.ozerov.learningplatform.service.EnrollmentService;
import ru.mephi.ozerov.learningplatform.service.QuizAttemptService;
import ru.mephi.ozerov.learningplatform.service.QuizService;
import ru.mephi.ozerov.learningplatform.service.ReviewService;
import ru.mephi.ozerov.learningplatform.service.SubmissionService;
import ru.mephi.ozerov.learningplatform.service.UserService;

/**
 * Наполняет пустую БД демонстрационными данными через сервисный слой, проходя все основные
 * сценарии: курс со структурой, запись студентов, задания и решения с оценками, тесты, отзывы.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DemoDataLoader {

    private final UserRepository userRepository;
    private final UserService userService;
    private final CategoryService categoryService;
    private final CourseService courseService;
    private final EnrollmentService enrollmentService;
    private final AssignmentService assignmentService;
    private final SubmissionService submissionService;
    private final QuizService quizService;
    private final QuizAttemptService quizAttemptService;
    private final ReviewService reviewService;

    /** @return true, если данные были загружены; false, если в БД уже есть пользователи. */
    @Transactional
    public boolean loadIfEmpty() {
        if (userRepository.count() > 0) {
            log.info("Demo data skipped: database is not empty");
            return false;
        }
        load();
        return true;
    }

    private void load() {
        Long petrov = user("Иван Петров", "ivan.petrov@mephi.ru", Role.TEACHER,
                new ProfileRequest("Доцент кафедры информатики, 10 лет преподаёт Java и базы данных",
                        null, "+7 900 000-00-01", "Москва"));
        Long smirnova = user("Мария Смирнова", "maria.smirnova@mephi.ru", Role.TEACHER, null);
        Long alice = user("Алиса Иванова", "alice@student.mephi.ru", Role.STUDENT,
                new ProfileRequest("Студентка 3 курса, увлекается backend-разработкой", null, null, "Москва"));
        Long boris = user("Борис Кузнецов", "boris@student.mephi.ru", Role.STUDENT, null);
        Long vera = user("Вера Соколова", "vera@student.mephi.ru", Role.STUDENT, null);
        user("Администратор", "admin@mephi.ru", Role.ADMIN, null);

        Long programming = categoryService.create(new CategoryRequest("Программирование", "Языки и фреймворки")).id();
        Long databases = categoryService.create(new CategoryRequest("Базы данных", "SQL, ORM, проектирование схем")).id();
        Long design = categoryService.create(new CategoryRequest("Дизайн", "UX/UI и визуальные коммуникации")).id();

        CourseDetailsResponse hibernate = courseService.create(new CreateCourseRequest(
                "Основы Hibernate",
                "ORM на практике: сущности, связи, ленивая загрузка и Spring Data JPA",
                petrov, databases, 36, LocalDate.now().plusDays(7), Set.of("Java", "Hibernate", "JPA"),
                List.of(
                        new CreateModuleRequest("Введение в ORM", "Зачем нужен ORM и как устроен JPA", null, List.of(
                                new LessonRequest("Что такое ORM", "Объектно-реляционное отображение и его компромиссы",
                                        "https://example.com/video/orm-intro", null),
                                new LessonRequest("Сущности и аннотации JPA", "@Entity, @Id, @Column, @Table", null, null))),
                        new CreateModuleRequest("Связи и ленивая загрузка", "Отношения между сущностями и стратегии загрузки", null, List.of(
                                new LessonRequest("Связи 1-1, 1-M, M-M", "@OneToOne, @OneToMany, @ManyToMany, mappedBy", null, null),
                                new LessonRequest("Lazy loading и проблема N+1", "LazyInitializationException, JOIN FETCH, EntityGraph",
                                        "https://example.com/video/lazy-loading", null))))));
        Long spring = courseService.create(new CreateCourseRequest(
                "Spring Boot для начинающих", "Создание REST-сервисов на Spring Boot",
                petrov, programming, 48, LocalDate.now().plusDays(14), Set.of("Java", "Spring", "Beginner"),
                List.of(new CreateModuleRequest("Первое приложение", null, null, List.of(
                        new LessonRequest("Spring Initializr и структура проекта", "Стартеры, автоконфигурация", null, null)))))).id();
        courseService.create(new CreateCourseRequest(
                "Основы UX-дизайна", "Исследование пользователей и прототипирование",
                smirnova, design, 24, LocalDate.now().plusDays(30), Set.of("UX", "Beginner"), List.of()));

        Long hibernateId = hibernate.id();
        CourseDetailsResponse.ModuleItem ormModule = hibernate.modules().get(0);
        CourseDetailsResponse.ModuleItem relationsModule = hibernate.modules().get(1);

        enrollmentService.enroll(hibernateId, alice);
        enrollmentService.enroll(hibernateId, boris);
        enrollmentService.enroll(hibernateId, vera);
        enrollmentService.enroll(spring, alice);

        Long entitiesTask = assignmentService.create(ormModule.lessons().get(1).id(), new AssignmentRequest(
                "Спроектировать сущности учебной платформы",
                "Опишите 5 сущностей с аннотациями JPA и связями между ними",
                LocalDateTime.now().plusDays(14), 100)).id();
        Long nPlusOneTask = assignmentService.create(relationsModule.lessons().get(1).id(), new AssignmentRequest(
                "Найти и устранить N+1", "Найдите N+1 в выданном коде и исправьте его с помощью JOIN FETCH",
                LocalDateTime.now().plusDays(21), 50)).id();

        Long aliceWork = submissionService.submit(entitiesTask, new SubmitAssignmentRequest(alice,
                "Сущности: User, Course, Module, Lesson, Enrollment. Связи описаны в приложенном файле.")).id();
        Long borisWork = submissionService.submit(entitiesTask, new SubmitAssignmentRequest(boris,
                "User и Course связаны через @ManyToMany")).id();
        submissionService.submit(nPlusOneTask, new SubmitAssignmentRequest(alice,
                "Добавила @EntityGraph(attributePaths = \"teacher\") в репозиторий"));
        submissionService.grade(aliceWork, new GradeSubmissionRequest(92, "Отличная работа, связи продуманы"));
        submissionService.grade(borisWork, new GradeSubmissionRequest(65, "Лучше вынести запись на курс в отдельную сущность"));

        QuizResponse ormQuiz = quizService.create(ormModule.id(), new CreateQuizRequest(
                "Тест: введение в ORM", "Проверка базовых понятий", 15, 60, List.of(
                        new QuestionRequest("Какая аннотация помечает класс как сущность JPA?", QuestionType.SINGLE_CHOICE,
                                List.of(right("@Entity"), wrong("@Table"), wrong("@Component"))),
                        new QuestionRequest("Какие типы связей поддерживает JPA?", QuestionType.MULTIPLE_CHOICE,
                                List.of(right("@OneToMany"), right("@ManyToMany"), wrong("@ManyToEverything"))),
                        new QuestionRequest("Какая стратегия загрузки по умолчанию у @OneToMany?", QuestionType.SINGLE_CHOICE,
                                List.of(right("LAZY"), wrong("EAGER"))))));
        quizService.create(relationsModule.id(), new CreateQuizRequest(
                "Тест: связи и ленивая загрузка", null, 10, 70, List.of(
                        new QuestionRequest("Когда возникает LazyInitializationException?", QuestionType.SINGLE_CHOICE,
                                List.of(right("При обращении к незагруженной связи после закрытия сессии"),
                                        wrong("При сохранении сущности без id"))),
                        new QuestionRequest("Как избежать N+1 запросов?", QuestionType.MULTIPLE_CHOICE,
                                List.of(right("JOIN FETCH"), right("@EntityGraph"), wrong("FetchType.EAGER везде"))))));

        Map<Long, List<Long>> allCorrect = correctAnswers(ormQuiz);
        quizAttemptService.takeQuiz(ormQuiz.id(), new TakeQuizRequest(alice, allCorrect));
        quizAttemptService.takeQuiz(ormQuiz.id(), new TakeQuizRequest(boris, firstAnswerOnly(allCorrect)));

        reviewService.create(hibernateId, new CreateReviewRequest(alice, 5, "Наконец-то поняла, откуда берётся N+1!"));
        reviewService.create(hibernateId, new CreateReviewRequest(boris, 4, "Полезно, но хотелось бы больше практики"));

        log.info("Demo data loaded: 6 users, 3 courses, 2 assignments, 2 quizzes. Try GET /api/courses/{}", hibernateId);
    }

    private Long user(String name, String email, Role role, ProfileRequest profile) {
        return userService.create(new CreateUserRequest(name, email, role, "password", profile)).id();
    }

    private static AnswerOptionRequest right(String text) {
        return new AnswerOptionRequest(text, true);
    }

    private static AnswerOptionRequest wrong(String text) {
        return new AnswerOptionRequest(text, false);
    }

    private static Map<Long, List<Long>> correctAnswers(QuizResponse quiz) {
        Map<Long, List<Long>> answers = new LinkedHashMap<>();
        for (QuizResponse.QuestionResponse question : quiz.questions()) {
            answers.put(question.id(), question.options().stream()
                    .filter(o -> Boolean.TRUE.equals(o.correct()))
                    .map(QuizResponse.OptionResponse::id)
                    .toList());
        }
        return answers;
    }

    private static Map<Long, List<Long>> firstAnswerOnly(Map<Long, List<Long>> correct) {
        Map.Entry<Long, List<Long>> first = correct.entrySet().iterator().next();
        return Map.of(first.getKey(), first.getValue());
    }
}
