package ru.mephi.ozerov.learningplatform;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import ru.mephi.ozerov.learningplatform.dto.assignment.AssignmentRequest;
import ru.mephi.ozerov.learningplatform.dto.assignment.AssignmentResponse;
import ru.mephi.ozerov.learningplatform.dto.assignment.GradeSubmissionRequest;
import ru.mephi.ozerov.learningplatform.dto.assignment.SubmitAssignmentRequest;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.mail.SentEmail;
import ru.mephi.ozerov.learningplatform.service.AssignmentService;
import ru.mephi.ozerov.learningplatform.service.SubmissionService;
import ru.mephi.ozerov.learningplatform.support.AbstractIntegrationTest;

@DisplayName("Письма студентам о задании и оценке")
class EmailNotificationIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private AssignmentService assignmentService;

    @Autowired
    private SubmissionService submissionService;

    @Test
    @DisplayName("новое задание уходит только записанным студентам, оценка — автору решения")
    void assignmentAndGradeAreEmailed() {
        User teacher = data.teacher();
        User alice = data.student();
        User boris = data.student();
        User outsider = data.student();
        Course course = data.course(teacher, 1, 1, 0);
        data.enroll(alice, course);
        data.enroll(boris, course);
        Long lessonId = course.getModules().get(0).getLessons().get(0).getId();

        AssignmentResponse assignment = assignmentService.create(lessonId, new AssignmentRequest(
                "Эссе", "Напишите конспект", LocalDateTime.now().plusDays(3), 100));

        assertThat(emailNotifier.captured())
                .extracting(SentEmail::to)
                .containsExactlyInAnyOrder(alice.getEmail(), boris.getEmail())
                .doesNotContain(outsider.getEmail());
        assertThat(emailNotifier.captured())
                .allSatisfy(mail -> {
                    assertThat(mail.subject()).contains("Эссе");
                    assertThat(mail.body()).contains(course.getTitle());
                });

        emailNotifier.clear();
        var submission = submissionService.submit(assignment.id(), new SubmitAssignmentRequest(alice.getId(), "Текст"));
        assertThat(emailNotifier.captured()).isEmpty();

        submissionService.grade(submission.id(), new GradeSubmissionRequest(80, "Хорошо"));

        assertThat(emailNotifier.captured()).singleElement().satisfies(mail -> {
            assertThat(mail.to()).isEqualTo(alice.getEmail());
            assertThat(mail.subject()).contains("Эссе");
            assertThat(mail.body()).contains("80").contains("100");
        });
    }
}
