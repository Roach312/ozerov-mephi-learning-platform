package ru.mephi.ozerov.learningplatform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityManager;
import java.util.List;
import org.hibernate.Hibernate;
import org.hibernate.LazyInitializationException;
import org.hibernate.loader.MultipleBagFetchException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import ru.mephi.ozerov.learningplatform.dto.course.CourseDetailsResponse;
import ru.mephi.ozerov.learningplatform.dto.user.CreateUserRequest;
import ru.mephi.ozerov.learningplatform.dto.user.ProfileRequest;
import ru.mephi.ozerov.learningplatform.dto.user.UserResponse;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.CourseModule;
import ru.mephi.ozerov.learningplatform.entity.Enrollment;
import ru.mephi.ozerov.learningplatform.entity.Role;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.repository.CourseModuleRepository;
import ru.mephi.ozerov.learningplatform.repository.CourseRepository;
import ru.mephi.ozerov.learningplatform.repository.EnrollmentRepository;
import ru.mephi.ozerov.learningplatform.repository.UserRepository;
import ru.mephi.ozerov.learningplatform.service.CourseService;
import ru.mephi.ozerov.learningplatform.service.UserService;
import ru.mephi.ozerov.learningplatform.support.AbstractIntegrationTest;
import ru.mephi.ozerov.learningplatform.support.QueryCounter;

/**
 * Ленивые связи действительно ленивые: вне транзакции (сессия закрыта, open-in-view выключен)
 * обращение к незагруженной связи падает, а разные способы предзагрузки это исправляют.
 */
@DisplayName("Ленивая загрузка (Lazy Loading)")
class LazyLoadingIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private CourseModuleRepository moduleRepository;

    @Autowired
    private CourseService courseService;

    @Autowired
    private UserService userService;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private QueryCounter queryCounter;

    @Nested
    @DisplayName("проблема: обращение к связям после закрытия сессии")
    class Problem {

        @Test
        @DisplayName("коллекция @OneToMany не загружена и бросает LazyInitializationException")
        void lazyCollectionThrowsOutsideTransaction() {
            Long courseId = data.course(data.teacher(), 2, 2, 0).getId();

            Course course = courseRepository.findById(courseId).orElseThrow();

            assertThat(Hibernate.isInitialized(course.getModules())).isFalse();
            assertThatThrownBy(() -> course.getModules().size())
                    .isInstanceOf(LazyInitializationException.class)
                    .hasMessageContaining("modules");
        }

        @Test
        @DisplayName("@ManyToOne(LAZY) — прокси: id доступен, остальные поля — нет")
        void lazyManyToOneIsUninitializedProxy() {
            User teacher = data.teacher();
            Long courseId = data.course(teacher, 0, 0, 0).getId();

            Course course = courseRepository.findById(courseId).orElseThrow();

            assertThat(Hibernate.isInitialized(course.getTeacher())).isFalse();
            assertThat(course.getTeacher().getId()).isEqualTo(teacher.getId());
            assertThatThrownBy(() -> course.getTeacher().getName())
                    .isInstanceOf(LazyInitializationException.class);
        }

        @Test
        @DisplayName("обратная сторона связи студент → записи тоже ленивая")
        void studentEnrollmentsAreLazy() {
            User student = data.student();
            data.enroll(student, data.course(data.teacher(), 0, 0, 0));

            User loaded = userRepository.findById(student.getId()).orElseThrow();

            assertThatThrownBy(() -> loaded.getEnrollments().isEmpty())
                    .isInstanceOf(LazyInitializationException.class);
        }
    }

    @Nested
    @DisplayName("решения")
    class Solutions {

        @Test
        @DisplayName("JOIN FETCH загружает коллекцию тем же запросом")
        void joinFetchInitializesCollection() {
            Long courseId = data.course(data.teacher(), 3, 1, 0).getId();

            Course course = courseRepository.findWithModulesById(courseId).orElseThrow();

            assertThat(Hibernate.isInitialized(course.getModules())).isTrue();
            assertThat(course.getModules()).extracting(CourseModule::getTitle)
                    .containsExactly("Модуль 1", "Модуль 2", "Модуль 3");
        }

        @Test
        @DisplayName("@EntityGraph загружает преподавателя, категорию и теги одним запросом")
        void entityGraphLoadsAssociations() {
            User teacher = data.teacher();
            Long courseId = data.course(teacher, 0, 0, 0).getId();

            QueryCounter.Counted<Course> counted = queryCounter.count(
                    () -> courseRepository.findDetailedById(courseId).orElseThrow());

            assertThat(counted.queries()).isEqualTo(1);
            assertThat(counted.result().getTeacher().getName()).isEqualTo(teacher.getName());
            assertThat(counted.result().getTags()).isEmpty();
        }

        @Test
        @DisplayName("@EntityGraph в производном запросе: записи на курс вместе со студентами")
        void entityGraphOnDerivedQuery() {
            Course course = data.course(data.teacher(), 0, 0, 0);
            User first = data.student();
            User second = data.student();
            data.enroll(first, course);
            data.enroll(second, course);

            List<Enrollment> enrollments = enrollmentRepository.findByCourseIdOrderByEnrolledAtAsc(course.getId());

            assertThat(enrollments).extracting(e -> e.getStudent().getName())
                    .containsExactly(first.getName(), second.getName());
        }

        @Test
        @DisplayName("Hibernate.initialize внутри транзакции")
        void initializeInsideTransaction() {
            Long courseId = data.course(data.teacher(), 2, 0, 0).getId();

            Course course = transactionTemplate.execute(status -> {
                Course c = courseRepository.findById(courseId).orElseThrow();
                Hibernate.initialize(c.getModules());
                return c;
            });

            assertThat(course.getModules()).hasSize(2);
        }

        @Test
        @DisplayName("сервис собирает DTO внутри транзакции — наружу уходят уже готовые данные")
        void serviceReturnsFullyLoadedDto() {
            Long courseId = data.course(data.teacher(), 2, 2, 1).getId();

            CourseDetailsResponse details = courseService.getDetails(courseId);

            assertThat(details.modules()).hasSize(2);
            assertThat(details.modules()).allSatisfy(module -> {
                assertThat(module.lessons()).hasSize(2);
                assertThat(module.lessons()).allSatisfy(lesson -> assertThat(lesson.assignments()).hasSize(1));
            });
        }
    }

    @Nested
    @DisplayName("подводные камни")
    class Pitfalls {

        @Test
        @DisplayName("одновременный JOIN FETCH двух List-коллекций → MultipleBagFetchException")
        void twoBagsCannotBeFetchedAtOnce() {
            data.course(data.teacher(), 1, 1, 0);

            assertThatThrownBy(() -> transactionTemplate.execute(status -> entityManager
                    .createQuery("select c from Course c join fetch c.modules m join fetch m.lessons", Course.class)
                    .getResultList()))
                    .hasRootCauseInstanceOf(MultipleBagFetchException.class);
        }

        @Test
        @DisplayName("обратная сторона @OneToOne (CourseModule.quiz) грузится сразу, несмотря на LAZY")
        void inverseOneToOneIsLoadedEagerly() {
            Long moduleId = data.course(data.teacher(), 1, 0, 0).getModules().get(0).getId();

            long plain = queryCounter.count(() -> moduleRepository.findById(moduleId).orElseThrow()).queries();
            long fetched = queryCounter.count(() -> moduleRepository.findWithLessonsById(moduleId).orElseThrow()).queries();

            // Без JOIN FETCH Hibernate отдельным запросом выясняет, есть ли у модуля тест.
            assertThat(plain).isEqualTo(2);
            assertThat(fetched).isEqualTo(1);
        }

        @Test
        @DisplayName("список пользователей с профилями — два запроса при любом размере (связь 1-1 однонаправленная)")
        void usersWithProfilesWithoutNPlusOne() {
            for (int i = 0; i < 5; i++) {
                userService.create(new CreateUserRequest("Студент " + i, "s" + i + "@test.local", Role.STUDENT,
                        "password", new ProfileRequest("bio " + i, null, null, "Москва")));
            }

            QueryCounter.Counted<List<UserResponse>> counted = queryCounter.count(() -> userService.findAll(null));

            assertThat(counted.queries()).isEqualTo(2);
            assertThat(counted.result()).hasSize(5)
                    .allSatisfy(user -> assertThat(user.profile().city()).isEqualTo("Москва"));
        }

        @Test
        @DisplayName("структура курса грузится фиксированным числом запросов — без N+1")
        void courseDetailsQueryCountDoesNotGrowWithCourseSize() {
            Long smallCourse = data.course(data.teacher(), 1, 1, 1).getId();
            Long bigCourse = data.course(data.teacher(), 5, 4, 3).getId();

            long smallQueries = queryCounter.count(() -> courseService.getDetails(smallCourse)).queries();
            long bigQueries = queryCounter.count(() -> courseService.getDetails(bigCourse)).queries();

            assertThat(bigQueries).isEqualTo(smallQueries);
        }
    }
}
