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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.mephi.ozerov.learningplatform.dto.analytics.QuizStatisticsResponse;
import ru.mephi.ozerov.learningplatform.dto.quiz.QuestionRequest;
import ru.mephi.ozerov.learningplatform.dto.quiz.QuizResponse;
import ru.mephi.ozerov.learningplatform.dto.quiz.QuizResultResponse;
import ru.mephi.ozerov.learningplatform.dto.quiz.TakeQuizRequest;
import ru.mephi.ozerov.learningplatform.security.AccessGuard;
import ru.mephi.ozerov.learningplatform.service.AnalyticsService;
import ru.mephi.ozerov.learningplatform.service.QuizAttemptService;
import ru.mephi.ozerov.learningplatform.service.QuizService;

@Tag(name = "Тесты", description = "Тесты модулей: вопросы, прохождение, результаты и статистика")
@RestController
@RequestMapping("/api/quizzes")
@RequiredArgsConstructor
public class QuizController {

    private final QuizService quizService;
    private final QuizAttemptService quizAttemptService;
    private final AnalyticsService analyticsService;
    private final AccessGuard access;

    @Operation(summary = "Тест с вопросами (includeAnswers=true — с правильными ответами)")
    @GetMapping("/{id}")
    public QuizResponse get(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean includeAnswers) {
        boolean showAnswers = includeAnswers && access.revealAnswersForQuiz(id);
        return quizService.get(id, showAnswers);
    }

    @Operation(summary = "Удалить тест (если его ещё не проходили)")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        access.requireQuizTeacher(id);
        quizService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Добавить вопрос")
    @PostMapping("/{id}/questions")
    public ResponseEntity<QuizResponse.QuestionResponse> addQuestion(@PathVariable Long id,
                                                                     @Valid @RequestBody QuestionRequest request) {
        access.requireQuizTeacher(id);
        QuizResponse.QuestionResponse question = quizService.addQuestion(id, request);
        return ResponseEntity.created(URI.create("/api/quizzes/" + id)).body(question);
    }

    @Operation(summary = "Пройти тест: ответы {questionId: [optionId, ...]}, балл считается автоматически")
    @PostMapping("/{id}/take")
    public ResponseEntity<QuizResultResponse> take(@PathVariable Long id, @Valid @RequestBody TakeQuizRequest request) {
        access.requireSelfStudentOrAdmin(request.studentId());
        QuizResultResponse result = quizAttemptService.takeQuiz(id, request);
        return ResponseEntity.created(URI.create("/api/quizzes/" + id + "/results")).body(result);
    }

    @Operation(summary = "Результаты всех попыток по тесту")
    @GetMapping("/{id}/results")
    public List<QuizResultResponse> results(@PathVariable Long id) {
        access.requireQuizTeacher(id);
        return quizAttemptService.findByQuiz(id);
    }

    @Operation(summary = "Статистика теста: средний балл, доля сдавших, сложность вопросов")
    @GetMapping("/{id}/statistics")
    public QuizStatisticsResponse statistics(@PathVariable Long id) {
        access.requireQuizTeacher(id);
        return analyticsService.quizStatistics(id);
    }
}
