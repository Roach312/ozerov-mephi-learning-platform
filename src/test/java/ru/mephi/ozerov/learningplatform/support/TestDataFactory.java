package ru.mephi.ozerov.learningplatform.support;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.mephi.ozerov.learningplatform.entity.Assignment;
import ru.mephi.ozerov.learningplatform.entity.Category;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.CourseModule;
import ru.mephi.ozerov.learningplatform.entity.Enrollment;
import ru.mephi.ozerov.learningplatform.entity.Lesson;
import ru.mephi.ozerov.learningplatform.entity.Role;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.repository.CategoryRepository;
import ru.mephi.ozerov.learningplatform.repository.CourseRepository;
import ru.mephi.ozerov.learningplatform.repository.EnrollmentRepository;
import ru.mephi.ozerov.learningplatform.repository.UserRepository;

/** Быстрое создание тестовых данных напрямую через репозитории. */
public class TestDataFactory {

    private final AtomicInteger sequence = new AtomicInteger();

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final PasswordEncoder passwordEncoder;

    public TestDataFactory(UserRepository userRepository,
                           CategoryRepository categoryRepository,
                           CourseRepository courseRepository,
                           EnrollmentRepository enrollmentRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User teacher() {
        return user("Преподаватель", Role.TEACHER);
    }

    public User student() {
        return user("Студент", Role.STUDENT);
    }

    public User user(String namePrefix, Role role) {
        int n = sequence.incrementAndGet();
        User user = new User(namePrefix + " " + n, "user" + n + "@test.local", role);
        user.setPasswordHash(passwordEncoder.encode("password"));
        return userRepository.save(user);
    }

    public Category category() {
        return categoryRepository.save(new Category("Категория " + sequence.incrementAndGet(), null));
    }

    /** Курс «модули × уроки × задания», сохранённый одним вызовом save() за счёт cascade PERSIST. */
    public Course course(User teacher, int modules, int lessonsPerModule, int assignmentsPerLesson) {
        Course course = new Course("Курс " + sequence.incrementAndGet(), "Описание", teacher, null);
        for (int m = 1; m <= modules; m++) {
            CourseModule module = new CourseModule("Модуль " + m, null, m);
            for (int l = 1; l <= lessonsPerModule; l++) {
                Lesson lesson = new Lesson("Урок " + m + "." + l, "Текст урока", null, l);
                for (int a = 1; a <= assignmentsPerLesson; a++) {
                    lesson.addAssignment(new Assignment("Задание " + m + "." + l + "." + a, "Условие",
                            LocalDateTime.now().plusDays(7), 100));
                }
                module.addLesson(lesson);
            }
            course.addModule(module);
        }
        return courseRepository.save(course);
    }

    public Enrollment enroll(User student, Course course) {
        return enrollmentRepository.save(new Enrollment(student, course));
    }
}
