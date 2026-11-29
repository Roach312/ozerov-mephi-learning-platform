package ru.mephi.ozerov.learningplatform.dto.enrollment;

import java.time.LocalDateTime;
import ru.mephi.ozerov.learningplatform.dto.course.CourseRef;
import ru.mephi.ozerov.learningplatform.dto.user.UserRef;
import ru.mephi.ozerov.learningplatform.entity.Enrollment;
import ru.mephi.ozerov.learningplatform.entity.EnrollmentStatus;

public record EnrollmentResponse(
        Long id,
        UserRef student,
        CourseRef course,
        LocalDateTime enrolledAt,
        EnrollmentStatus status) {

    public static EnrollmentResponse from(Enrollment enrollment) {
        return new EnrollmentResponse(enrollment.getId(), UserRef.from(enrollment.getStudent()),
                CourseRef.from(enrollment.getCourse()), enrollment.getEnrolledAt(), enrollment.getStatus());
    }
}
