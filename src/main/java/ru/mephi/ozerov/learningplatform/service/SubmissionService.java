package ru.mephi.ozerov.learningplatform.service;

import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.ozerov.learningplatform.dto.assignment.GradeSubmissionRequest;
import ru.mephi.ozerov.learningplatform.dto.assignment.SubmissionResponse;
import ru.mephi.ozerov.learningplatform.dto.assignment.SubmitAssignmentRequest;
import ru.mephi.ozerov.learningplatform.entity.Assignment;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.Submission;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.event.SubmissionGradedEvent;
import ru.mephi.ozerov.learningplatform.event.SubmissionReceivedEvent;
import ru.mephi.ozerov.learningplatform.exception.BusinessRuleException;
import ru.mephi.ozerov.learningplatform.exception.ConflictException;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;
import ru.mephi.ozerov.learningplatform.repository.AssignmentRepository;
import ru.mephi.ozerov.learningplatform.repository.SubmissionRepository;
import ru.mephi.ozerov.learningplatform.repository.UserRepository;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final AssignmentRepository assignmentRepository;
    private final UserRepository userRepository;
    private final ParticipantGuard participants;
    private final ApplicationEventPublisher events;

    /**
     * Принимает решение. Повторная отправка запрещена: проверка здесь даёт понятную ошибку,
     * а уникальный ключ (assignment_id, student_id) защищает от гонки параллельных запросов.
     */
    @Transactional
    public SubmissionResponse submit(Long assignmentId, SubmitAssignmentRequest request) {
        Assignment assignment = assignmentRepository.findWithCourseById(assignmentId)
                .orElseThrow(() -> NotFoundException.of("задание", assignmentId));
        User student = participants.requireStudent(request.studentId());
        Course course = assignment.getLesson().getModule().getCourse();
        participants.requireEnrolled(student, course);
        if (submissionRepository.existsByAssignmentIdAndStudentId(assignmentId, student.getId())) {
            throw new ConflictException("Студент «%s» уже отправил решение задания «%s»"
                    .formatted(student.getName(), assignment.getTitle()));
        }

        Submission submission = submissionRepository.save(
                new Submission(assignment, student, request.content(), LocalDateTime.now()));
        events.publishEvent(new SubmissionReceivedEvent(course.getTeacher().getId(), student.getName(), assignment.getTitle()));
        log.info("Submission received: id={}, assignmentId={}, studentId={}, late={}",
                submission.getId(), assignmentId, student.getId(), submission.isLate());
        return SubmissionResponse.from(submission);
    }

    @Transactional
    public SubmissionResponse grade(Long submissionId, GradeSubmissionRequest request) {
        Submission submission = submissionRepository.findRequired(submissionId);
        Assignment assignment = submission.getAssignment();
        if (request.score() > assignment.getMaxScore()) {
            throw new BusinessRuleException("Оценка %d больше максимального балла %d за задание «%s»"
                    .formatted(request.score(), assignment.getMaxScore(), assignment.getTitle()));
        }
        submission.grade(request.score(), request.feedback(), LocalDateTime.now());
        events.publishEvent(new SubmissionGradedEvent(submission.getStudent().getId(), assignment.getTitle(),
                request.score(), assignment.getMaxScore()));
        log.info("Submission graded: id={}, score={}/{}", submissionId, request.score(), assignment.getMaxScore());
        return SubmissionResponse.from(submission);
    }

    public SubmissionResponse get(Long id) {
        return SubmissionResponse.from(submissionRepository.findRequired(id));
    }

    public List<SubmissionResponse> findByAssignment(Long assignmentId) {
        if (!assignmentRepository.existsById(assignmentId)) {
            throw NotFoundException.of("задание", assignmentId);
        }
        return submissionRepository.findByAssignmentIdOrderBySubmittedAtAsc(assignmentId).stream()
                .map(SubmissionResponse::from)
                .toList();
    }

    public List<SubmissionResponse> findByStudent(Long studentId) {
        if (!userRepository.existsById(studentId)) {
            throw NotFoundException.of("пользователь", studentId);
        }
        return submissionRepository.findByStudentIdOrderBySubmittedAtDesc(studentId).stream()
                .map(SubmissionResponse::from)
                .toList();
    }
}
