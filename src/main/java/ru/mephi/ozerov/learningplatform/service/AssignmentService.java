package ru.mephi.ozerov.learningplatform.service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.ozerov.learningplatform.dto.assignment.AssignmentRequest;
import ru.mephi.ozerov.learningplatform.dto.assignment.AssignmentResponse;
import ru.mephi.ozerov.learningplatform.dto.assignment.StudentAssignmentResponse;
import ru.mephi.ozerov.learningplatform.entity.Assignment;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.Lesson;
import ru.mephi.ozerov.learningplatform.entity.Submission;
import ru.mephi.ozerov.learningplatform.event.AssignmentCreatedEvent;
import ru.mephi.ozerov.learningplatform.exception.ConflictException;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;
import ru.mephi.ozerov.learningplatform.repository.AssignmentRepository;
import ru.mephi.ozerov.learningplatform.repository.LessonRepository;
import ru.mephi.ozerov.learningplatform.repository.SubmissionRepository;
import ru.mephi.ozerov.learningplatform.repository.UserRepository;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final LessonRepository lessonRepository;
    private final SubmissionRepository submissionRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher events;

    @Transactional
    public AssignmentResponse create(Long lessonId, AssignmentRequest request) {
        Lesson lesson = lessonRepository.findWithCourseById(lessonId).orElseThrow(() -> NotFoundException.of("урок", lessonId));
        int maxScore = request.maxScore() != null ? request.maxScore() : Assignment.DEFAULT_MAX_SCORE;
        Assignment assignment = new Assignment(request.title().trim(), request.description(), request.dueDate(), maxScore);
        assignment.setLesson(lesson);
        assignmentRepository.save(assignment);

        Course course = lesson.getModule().getCourse();
        events.publishEvent(new AssignmentCreatedEvent(course.getId(), course.getTitle(), assignment.getTitle()));
        log.info("Assignment created: id={}, lessonId={}, courseId={}", assignment.getId(), lessonId, course.getId());
        return AssignmentResponse.from(assignment);
    }

    public AssignmentResponse get(Long id) {
        return AssignmentResponse.from(assignmentRepository.findRequired(id));
    }

    public List<AssignmentResponse> findByLesson(Long lessonId) {
        if (!lessonRepository.existsById(lessonId)) {
            throw NotFoundException.of("урок", lessonId);
        }
        return assignmentRepository.findByLessonIdOrderByIdAsc(lessonId).stream().map(AssignmentResponse::from).toList();
    }

    /** Задания всех курсов студента с отметкой о сдаче — два запроса вместо N+1. */
    public List<StudentAssignmentResponse> findForStudent(Long studentId) {
        if (!userRepository.existsById(studentId)) {
            throw NotFoundException.of("пользователь", studentId);
        }
        Map<Long, Submission> submissionsByAssignment = submissionRepository.findByStudentIdOrderBySubmittedAtDesc(studentId)
                .stream()
                .collect(Collectors.toMap(s -> s.getAssignment().getId(), Function.identity()));
        return assignmentRepository.findAllForStudent(studentId).stream()
                .map(a -> StudentAssignmentResponse.from(a, submissionsByAssignment.get(a.getId())))
                .toList();
    }

    @Transactional
    public AssignmentResponse update(Long id, AssignmentRequest request) {
        Assignment assignment = assignmentRepository.findRequired(id);
        assignment.setTitle(request.title().trim());
        assignment.setDescription(request.description());
        assignment.setDueDate(request.dueDate());
        if (request.maxScore() != null) {
            assignment.setMaxScore(request.maxScore());
        }
        return AssignmentResponse.from(assignment);
    }

    @Transactional
    public void delete(Long id) {
        Assignment assignment = assignmentRepository.findWithCourseById(id)
                .orElseThrow(() -> NotFoundException.of("задание", id));
        if (submissionRepository.existsByAssignmentId(id)) {
            throw new ConflictException("Нельзя удалить задание «%s»: по нему уже есть решения"
                    .formatted(assignment.getTitle()));
        }
        assignment.getLesson().removeAssignment(assignment);
        log.info("Assignment deleted: id={}", id);
    }
}
