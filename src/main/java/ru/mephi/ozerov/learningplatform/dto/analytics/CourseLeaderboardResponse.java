package ru.mephi.ozerov.learningplatform.dto.analytics;

import java.util.List;
import ru.mephi.ozerov.learningplatform.dto.course.CourseRef;
import ru.mephi.ozerov.learningplatform.dto.user.UserRef;

/** Рейтинг студентов курса по courseScorePercent; при равенстве баллов место общее. */
public record CourseLeaderboardResponse(CourseRef course, List<Entry> entries) {

    public record Entry(int rank, UserRef student, CourseProgress progress) {
    }
}
