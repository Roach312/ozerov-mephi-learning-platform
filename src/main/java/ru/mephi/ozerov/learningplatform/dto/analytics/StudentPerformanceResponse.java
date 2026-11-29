package ru.mephi.ozerov.learningplatform.dto.analytics;

import java.util.List;
import ru.mephi.ozerov.learningplatform.dto.course.CourseRef;
import ru.mephi.ozerov.learningplatform.dto.user.UserRef;
import ru.mephi.ozerov.learningplatform.entity.EnrollmentStatus;

public record StudentPerformanceResponse(UserRef student, List<CoursePerformance> courses) {

    public record CoursePerformance(CourseRef course, EnrollmentStatus status, CourseProgress progress) {
    }
}
