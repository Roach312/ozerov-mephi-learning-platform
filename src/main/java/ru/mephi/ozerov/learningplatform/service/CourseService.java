package ru.mephi.ozerov.learningplatform.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.ozerov.learningplatform.dto.PageResponse;
import ru.mephi.ozerov.learningplatform.dto.content.CreateModuleRequest;
import ru.mephi.ozerov.learningplatform.dto.course.CourseDetailsResponse;
import ru.mephi.ozerov.learningplatform.dto.course.CourseResponse;
import ru.mephi.ozerov.learningplatform.dto.course.CreateCourseRequest;
import ru.mephi.ozerov.learningplatform.dto.course.UpdateCourseRequest;
import ru.mephi.ozerov.learningplatform.entity.Category;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.CourseModule;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.exception.ConflictException;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;
import ru.mephi.ozerov.learningplatform.repository.CategoryRepository;
import ru.mephi.ozerov.learningplatform.repository.CourseModuleRepository;
import ru.mephi.ozerov.learningplatform.repository.CourseRepository;
import ru.mephi.ozerov.learningplatform.repository.CourseReviewRepository;
import ru.mephi.ozerov.learningplatform.repository.CourseSpecifications;
import ru.mephi.ozerov.learningplatform.repository.EnrollmentRepository;
import ru.mephi.ozerov.learningplatform.repository.LessonRepository;
import ru.mephi.ozerov.learningplatform.repository.QuizSubmissionRepository;
import ru.mephi.ozerov.learningplatform.repository.SubmissionRepository;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseService {

    private final CourseRepository courseRepository;
    private final CourseModuleRepository moduleRepository;
    private final LessonRepository lessonRepository;
    private final CategoryRepository categoryRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final CourseReviewRepository reviewRepository;
    private final SubmissionRepository submissionRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;
    private final TagService tagService;
    private final ParticipantGuard participants;

    /** Курс вместе с вложенными модулями и уроками сохраняется одним save() за счёт cascade PERSIST. */
    @Transactional
    public CourseDetailsResponse create(CreateCourseRequest request) {
        User teacher = participants.requireTeacher(request.teacherId());
        Course course = new Course(request.title().trim(), request.description(), teacher,
                findCategory(request.categoryId()));
        course.setDurationHours(request.durationHours());
        course.setStartDate(request.startDate());
        tagService.resolve(request.tags()).forEach(course::addTag);

        List<CreateModuleRequest> modules = request.modules() == null ? List.of() : request.modules();
        for (int i = 0; i < modules.size(); i++) {
            course.addModule(CourseContentFactory.module(modules.get(i), i + 1));
        }
        courseRepository.save(course);
        log.info("Course created: id={}, title='{}', teacherId={}, modules={}",
                course.getId(), course.getTitle(), teacher.getId(), course.getModules().size());
        return CourseDetailsResponse.from(course, course.getModules(), 0, null);
    }

    public PageResponse<CourseResponse> search(String text, Long categoryId, Long teacherId, String tag,
                                               Pageable pageable) {
        return PageResponse.from(courseRepository
                .findAll(CourseSpecifications.matching(text, categoryId, teacherId, tag), pageable)
                .map(CourseResponse::from));
    }

    /**
     * Полная структура курса фиксированным числом запросов, независимо от размера курса:
     * курс + преподаватель + категория + теги, затем модули с уроками, затем уроки с заданиями.
     * DTO собирается внутри транзакции, поэтому наружу ленивые прокси не утекают.
     */
    public CourseDetailsResponse getDetails(Long id) {
        Course course = courseRepository.findDetailedById(id).orElseThrow(() -> NotFoundException.of("курс", id));
        List<CourseModule> modules = moduleRepository.findAllWithLessonsByCourseId(id);
        lessonRepository.findAllWithAssignmentsByCourseId(id);
        return CourseDetailsResponse.from(course, modules,
                enrollmentRepository.countByCourseId(id), reviewRepository.findAverageRating(id));
    }

    @Transactional
    public CourseResponse update(Long id, UpdateCourseRequest request) {
        Course course = courseRepository.findDetailedById(id).orElseThrow(() -> NotFoundException.of("курс", id));
        course.setTitle(request.title().trim());
        course.setDescription(request.description());
        if (!course.getTeacher().getId().equals(request.teacherId())) {
            course.setTeacher(participants.requireTeacher(request.teacherId()));
        }
        course.setCategory(findCategory(request.categoryId()));
        course.setDurationHours(request.durationHours());
        course.setStartDate(request.startDate());
        if (request.tags() != null) {
            course.clearTags();
            tagService.resolve(request.tags()).forEach(course::addTag);
        }
        log.info("Course updated: id={}", id);
        return CourseResponse.from(course);
    }

    /**
     * Учебный контент (модули, уроки, задания, тесты) удаляется каскадно. Курс, по которому уже
     * есть активность студентов, удалить нельзя — иначе пропала бы история обучения.
     */
    @Transactional
    public void delete(Long id) {
        Course course = courseRepository.findRequired(id);
        ensureNoStudentActivity(course);
        courseRepository.delete(course);
        log.info("Course deleted: id={}, title='{}'", id, course.getTitle());
    }

    private void ensureNoStudentActivity(Course course) {
        Long id = course.getId();
        if (enrollmentRepository.existsByCourseId(id)) {
            throw new ConflictException("Нельзя удалить курс «%s»: на него записаны студенты. Сначала отпишите их"
                    .formatted(course.getTitle()));
        }
        if (submissionRepository.existsByAssignment_Lesson_Module_Course_Id(id)
                || quizSubmissionRepository.existsByQuiz_Module_Course_Id(id)) {
            throw new ConflictException("Нельзя удалить курс «%s»: по нему есть решения заданий или результаты тестов"
                    .formatted(course.getTitle()));
        }
        if (reviewRepository.existsByCourseId(id)) {
            throw new ConflictException("Нельзя удалить курс «%s»: у него есть отзывы студентов"
                    .formatted(course.getTitle()));
        }
    }

    private Category findCategory(Long categoryId) {
        return categoryId == null ? null : categoryRepository.findRequired(categoryId);
    }
}
