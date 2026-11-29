package ru.mephi.ozerov.learningplatform.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.ozerov.learningplatform.dto.enrollment.EnrollmentResponse;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.Enrollment;
import ru.mephi.ozerov.learningplatform.entity.EnrollmentStatus;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.event.StudentEnrolledEvent;
import ru.mephi.ozerov.learningplatform.exception.ConflictException;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;
import ru.mephi.ozerov.learningplatform.repository.CourseRepository;
import ru.mephi.ozerov.learningplatform.repository.EnrollmentRepository;
import ru.mephi.ozerov.learningplatform.repository.UserRepository;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final ParticipantGuard participants;
    private final ApplicationEventPublisher events;

    @Transactional
    public EnrollmentResponse enroll(Long courseId, Long studentId) {
        Course course = courseRepository.findRequired(courseId);
        User student = participants.requireStudent(studentId);
        if (enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId)) {
            throw new ConflictException("Студент «%s» уже записан на курс «%s»"
                    .formatted(student.getName(), course.getTitle()));
        }
        Enrollment enrollment = enrollmentRepository.save(new Enrollment(student, course));
        events.publishEvent(new StudentEnrolledEvent(studentId, course.getTitle()));
        log.info("Student enrolled: studentId={}, courseId={}", studentId, courseId);
        return EnrollmentResponse.from(enrollment);
    }

    @Transactional
    public void unenroll(Long courseId, Long studentId) {
        Enrollment enrollment = enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId)
                .orElseThrow(() -> new NotFoundException(
                        "Студент id=%d не записан на курс id=%d".formatted(studentId, courseId)));
        enrollmentRepository.delete(enrollment);
        log.info("Student unenrolled: studentId={}, courseId={}", studentId, courseId);
    }

    @Transactional
    public EnrollmentResponse updateStatus(Long enrollmentId, EnrollmentStatus status) {
        Enrollment enrollment = enrollmentRepository.findRequired(enrollmentId);
        enrollment.setStatus(status);
        log.info("Enrollment status changed: id={}, status={}", enrollmentId, status);
        return EnrollmentResponse.from(enrollment);
    }

    public List<EnrollmentResponse> findStudentsOfCourse(Long courseId) {
        if (!courseRepository.existsById(courseId)) {
            throw NotFoundException.of("курс", courseId);
        }
        return enrollmentRepository.findByCourseIdOrderByEnrolledAtAsc(courseId).stream()
                .map(EnrollmentResponse::from)
                .toList();
    }

    public List<EnrollmentResponse> findCoursesOfStudent(Long studentId) {
        if (!userRepository.existsById(studentId)) {
            throw NotFoundException.of("пользователь", studentId);
        }
        return enrollmentRepository.findByStudentIdOrderByEnrolledAtDesc(studentId).stream()
                .map(EnrollmentResponse::from)
                .toList();
    }
}
