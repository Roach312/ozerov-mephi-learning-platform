package ru.mephi.ozerov.learningplatform.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import ru.mephi.ozerov.learningplatform.dto.assignment.AssignmentRequest;
import ru.mephi.ozerov.learningplatform.dto.assignment.AssignmentResponse;
import ru.mephi.ozerov.learningplatform.dto.assignment.GradeSubmissionRequest;
import ru.mephi.ozerov.learningplatform.dto.assignment.SubmissionResponse;
import ru.mephi.ozerov.learningplatform.dto.assignment.SubmitAssignmentRequest;
import ru.mephi.ozerov.learningplatform.security.AccessGuard;
import ru.mephi.ozerov.learningplatform.service.AssignmentService;
import ru.mephi.ozerov.learningplatform.service.SubmissionService;

@Tag(name = "Задания и решения", description = "Домашние задания, отправка решений и оценивание")
@RestController
@RequiredArgsConstructor
public class AssignmentController {

    private final AssignmentService assignmentService;
    private final SubmissionService submissionService;
    private final AccessGuard access;

    @Operation(summary = "Задание")
    @GetMapping("/api/assignments/{id}")
    public AssignmentResponse get(@PathVariable Long id) {
        return assignmentService.get(id);
    }

    @Operation(summary = "Обновить задание")
    @PutMapping("/api/assignments/{id}")
    public AssignmentResponse update(@PathVariable Long id, @Valid @RequestBody AssignmentRequest request) {
        access.requireAssignmentTeacher(id);
        return assignmentService.update(id, request);
    }

    @Operation(summary = "Удалить задание (если по нему ещё нет решений)")
    @DeleteMapping("/api/assignments/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        access.requireAssignmentTeacher(id);
        assignmentService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Отправить решение (один раз на задание)")
    @PostMapping("/api/assignments/{id}/submit")
    public ResponseEntity<SubmissionResponse> submit(@PathVariable Long id,
                                                     @Valid @RequestBody SubmitAssignmentRequest request) {
        access.requireSelfStudentOrAdmin(request.studentId());
        SubmissionResponse submission = submissionService.submit(id, request);
        return ResponseEntity.created(URI.create("/api/submissions/" + submission.id())).body(submission);
    }

    @Operation(summary = "Все решения по заданию — для проверки преподавателем")
    @GetMapping("/api/assignments/{id}/submissions")
    public List<SubmissionResponse> submissions(@PathVariable Long id) {
        access.requireAssignmentTeacher(id);
        return submissionService.findByAssignment(id);
    }

    @Operation(summary = "Решение")
    @GetMapping("/api/submissions/{id}")
    public SubmissionResponse submission(@PathVariable Long id) {
        access.requireCanReadSubmission(id);
        return submissionService.get(id);
    }

    @Operation(summary = "Выставить оценку и комментарий")
    @PutMapping("/api/submissions/{id}/grade")
    public SubmissionResponse grade(@PathVariable Long id, @Valid @RequestBody GradeSubmissionRequest request) {
        access.requireCanGradeSubmission(id);
        return submissionService.grade(id, request);
    }
}
