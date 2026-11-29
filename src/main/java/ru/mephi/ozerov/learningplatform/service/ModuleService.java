package ru.mephi.ozerov.learningplatform.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.ozerov.learningplatform.dto.content.CreateModuleRequest;
import ru.mephi.ozerov.learningplatform.dto.content.ModuleResponse;
import ru.mephi.ozerov.learningplatform.dto.content.UpdateModuleRequest;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.CourseModule;
import ru.mephi.ozerov.learningplatform.exception.ConflictException;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;
import ru.mephi.ozerov.learningplatform.repository.CourseModuleRepository;
import ru.mephi.ozerov.learningplatform.repository.CourseRepository;
import ru.mephi.ozerov.learningplatform.repository.QuizSubmissionRepository;
import ru.mephi.ozerov.learningplatform.repository.SubmissionRepository;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ModuleService {

    private final CourseRepository courseRepository;
    private final CourseModuleRepository moduleRepository;
    private final SubmissionRepository submissionRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;

    @Transactional
    public ModuleResponse addModule(Long courseId, CreateModuleRequest request) {
        Course course = courseRepository.findRequired(courseId);
        CourseModule module = CourseContentFactory.module(request, moduleRepository.findMaxOrderIndex(courseId) + 1);
        module.setCourse(course);
        moduleRepository.save(module);
        log.info("Module added: id={}, courseId={}, lessons={}", module.getId(), courseId, module.getLessons().size());
        return ModuleResponse.from(module);
    }

    public ModuleResponse get(Long id) {
        return moduleRepository.findWithLessonsById(id)
                .map(ModuleResponse::from)
                .orElseThrow(() -> NotFoundException.of("модуль", id));
    }

    public List<ModuleResponse> findByCourse(Long courseId) {
        if (!courseRepository.existsById(courseId)) {
            throw NotFoundException.of("курс", courseId);
        }
        return moduleRepository.findAllWithLessonsByCourseId(courseId).stream().map(ModuleResponse::from).toList();
    }

    @Transactional
    public ModuleResponse update(Long id, UpdateModuleRequest request) {
        CourseModule module = moduleRepository.findWithLessonsById(id).orElseThrow(() -> NotFoundException.of("модуль", id));
        module.setTitle(request.title().trim());
        module.setDescription(request.description());
        module.setOrderIndex(request.orderIndex());
        return ModuleResponse.from(module);
    }

    /** Модуль удаляется через orphanRemoval коллекции Course.modules вместе с уроками, заданиями и тестом. */
    @Transactional
    public void delete(Long id) {
        CourseModule module = moduleRepository.findWithCourseById(id).orElseThrow(() -> NotFoundException.of("модуль", id));
        if (submissionRepository.existsByAssignment_Lesson_Module_Id(id) || quizSubmissionRepository.existsByQuiz_Module_Id(id)) {
            throw new ConflictException("Нельзя удалить модуль «%s»: по нему есть решения или результаты тестов"
                    .formatted(module.getTitle()));
        }
        module.getCourse().removeModule(module);
        log.info("Module deleted: id={}", id);
    }
}
