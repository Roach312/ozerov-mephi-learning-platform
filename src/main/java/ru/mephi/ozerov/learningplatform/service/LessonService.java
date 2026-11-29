package ru.mephi.ozerov.learningplatform.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.ozerov.learningplatform.dto.content.LessonRequest;
import ru.mephi.ozerov.learningplatform.dto.content.LessonResponse;
import ru.mephi.ozerov.learningplatform.entity.CourseModule;
import ru.mephi.ozerov.learningplatform.entity.Lesson;
import ru.mephi.ozerov.learningplatform.exception.ConflictException;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;
import ru.mephi.ozerov.learningplatform.repository.CourseModuleRepository;
import ru.mephi.ozerov.learningplatform.repository.LessonRepository;
import ru.mephi.ozerov.learningplatform.repository.SubmissionRepository;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LessonService {

    private final CourseModuleRepository moduleRepository;
    private final LessonRepository lessonRepository;
    private final SubmissionRepository submissionRepository;

    @Transactional
    public LessonResponse addLesson(Long moduleId, LessonRequest request) {
        CourseModule module = moduleRepository.findRequired(moduleId);
        Lesson lesson = CourseContentFactory.lesson(request, lessonRepository.findMaxOrderIndex(moduleId) + 1);
        lesson.setModule(module);
        lessonRepository.save(lesson);
        log.info("Lesson added: id={}, moduleId={}", lesson.getId(), moduleId);
        return LessonResponse.from(lesson);
    }

    public LessonResponse get(Long id) {
        return LessonResponse.from(lessonRepository.findRequired(id));
    }

    public List<LessonResponse> findByModule(Long moduleId) {
        if (!moduleRepository.existsById(moduleId)) {
            throw NotFoundException.of("модуль", moduleId);
        }
        return lessonRepository.findByModuleIdOrderByOrderIndexAsc(moduleId).stream().map(LessonResponse::from).toList();
    }

    @Transactional
    public LessonResponse update(Long id, LessonRequest request) {
        Lesson lesson = lessonRepository.findRequired(id);
        lesson.setTitle(request.title().trim());
        lesson.setContent(request.content());
        lesson.setVideoUrl(request.videoUrl());
        if (request.orderIndex() != null) {
            lesson.setOrderIndex(request.orderIndex());
        }
        return LessonResponse.from(lesson);
    }

    @Transactional
    public void delete(Long id) {
        Lesson lesson = lessonRepository.findWithCourseById(id).orElseThrow(() -> NotFoundException.of("урок", id));
        if (submissionRepository.existsByAssignment_Lesson_Id(id)) {
            throw new ConflictException("Нельзя удалить урок «%s»: по его заданиям есть решения студентов"
                    .formatted(lesson.getTitle()));
        }
        lesson.getModule().removeLesson(lesson);
        log.info("Lesson deleted: id={}", id);
    }
}
