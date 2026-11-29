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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.mephi.ozerov.learningplatform.dto.assignment.AssignmentRequest;
import ru.mephi.ozerov.learningplatform.dto.assignment.AssignmentResponse;
import ru.mephi.ozerov.learningplatform.dto.content.LessonRequest;
import ru.mephi.ozerov.learningplatform.dto.content.LessonResponse;
import ru.mephi.ozerov.learningplatform.security.AccessGuard;
import ru.mephi.ozerov.learningplatform.service.AssignmentService;
import ru.mephi.ozerov.learningplatform.service.LessonService;

@Tag(name = "Уроки", description = "Учебные материалы и задания урока")
@RestController
@RequestMapping("/api/lessons")
@RequiredArgsConstructor
public class LessonController {

    private final LessonService lessonService;
    private final AssignmentService assignmentService;
    private final AccessGuard access;

    @Operation(summary = "Урок")
    @GetMapping("/{id}")
    public LessonResponse get(@PathVariable Long id) {
        return lessonService.get(id);
    }

    @Operation(summary = "Обновить материалы урока")
    @PutMapping("/{id}")
    public LessonResponse update(@PathVariable Long id, @Valid @RequestBody LessonRequest request) {
        access.requireLessonTeacher(id);
        return lessonService.update(id, request);
    }

    @Operation(summary = "Удалить урок вместе с заданиями")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        access.requireLessonTeacher(id);
        lessonService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Задания урока")
    @GetMapping("/{id}/assignments")
    public List<AssignmentResponse> assignments(@PathVariable Long id) {
        return assignmentService.findByLesson(id);
    }

    @Operation(summary = "Создать задание к уроку (записанные студенты получат уведомление)")
    @PostMapping("/{id}/assignments")
    public ResponseEntity<AssignmentResponse> createAssignment(@PathVariable Long id,
                                                               @Valid @RequestBody AssignmentRequest request) {
        access.requireLessonTeacher(id);
        AssignmentResponse assignment = assignmentService.create(id, request);
        return ResponseEntity.created(URI.create("/api/assignments/" + assignment.id())).body(assignment);
    }
}
