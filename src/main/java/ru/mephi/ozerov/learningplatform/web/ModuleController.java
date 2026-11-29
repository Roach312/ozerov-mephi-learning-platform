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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.mephi.ozerov.learningplatform.dto.content.LessonRequest;
import ru.mephi.ozerov.learningplatform.dto.content.LessonResponse;
import ru.mephi.ozerov.learningplatform.dto.content.ModuleResponse;
import ru.mephi.ozerov.learningplatform.dto.content.UpdateModuleRequest;
import ru.mephi.ozerov.learningplatform.dto.quiz.CreateQuizRequest;
import ru.mephi.ozerov.learningplatform.dto.quiz.QuizResponse;
import ru.mephi.ozerov.learningplatform.security.AccessGuard;
import ru.mephi.ozerov.learningplatform.service.LessonService;
import ru.mephi.ozerov.learningplatform.service.ModuleService;
import ru.mephi.ozerov.learningplatform.service.QuizService;

@Tag(name = "Модули", description = "Модули курса, их уроки и тест модуля")
@RestController
@RequestMapping("/api/modules")
@RequiredArgsConstructor
public class ModuleController {

    private final ModuleService moduleService;
    private final LessonService lessonService;
    private final QuizService quizService;
    private final AccessGuard access;

    @Operation(summary = "Модуль с уроками")
    @GetMapping("/{id}")
    public ModuleResponse get(@PathVariable Long id) {
        return moduleService.get(id);
    }

    @Operation(summary = "Обновить модуль")
    @PutMapping("/{id}")
    public ModuleResponse update(@PathVariable Long id, @Valid @RequestBody UpdateModuleRequest request) {
        access.requireModuleTeacher(id);
        return moduleService.update(id, request);
    }

    @Operation(summary = "Удалить модуль вместе с уроками, заданиями и тестом")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        access.requireModuleTeacher(id);
        moduleService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Уроки модуля")
    @GetMapping("/{id}/lessons")
    public List<LessonResponse> lessons(@PathVariable Long id) {
        return lessonService.findByModule(id);
    }

    @Operation(summary = "Добавить урок в модуль")
    @PostMapping("/{id}/lessons")
    public ResponseEntity<LessonResponse> addLesson(@PathVariable Long id, @Valid @RequestBody LessonRequest request) {
        access.requireModuleTeacher(id);
        LessonResponse lesson = lessonService.addLesson(id, request);
        return ResponseEntity.created(URI.create("/api/lessons/" + lesson.id())).body(lesson);
    }

    @Operation(summary = "Тест модуля (includeAnswers=true — с правильными ответами, для преподавателя)")
    @GetMapping("/{id}/quiz")
    public QuizResponse quiz(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean includeAnswers) {
        boolean showAnswers = includeAnswers && access.revealAnswersForModule(id);
        return quizService.getByModule(id, showAnswers);
    }

    @Operation(summary = "Создать тест модуля с вопросами и вариантами ответов")
    @PostMapping("/{id}/quiz")
    public ResponseEntity<QuizResponse> createQuiz(@PathVariable Long id, @Valid @RequestBody CreateQuizRequest request) {
        access.requireModuleTeacher(id);
        QuizResponse quiz = quizService.create(id, request);
        return ResponseEntity.created(URI.create("/api/quizzes/" + quiz.id())).body(quiz);
    }
}
