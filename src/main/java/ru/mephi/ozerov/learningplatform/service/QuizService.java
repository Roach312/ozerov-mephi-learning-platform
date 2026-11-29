package ru.mephi.ozerov.learningplatform.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.ozerov.learningplatform.dto.quiz.AnswerOptionRequest;
import ru.mephi.ozerov.learningplatform.dto.quiz.CreateQuizRequest;
import ru.mephi.ozerov.learningplatform.dto.quiz.QuestionRequest;
import ru.mephi.ozerov.learningplatform.dto.quiz.QuizResponse;
import ru.mephi.ozerov.learningplatform.entity.AnswerOption;
import ru.mephi.ozerov.learningplatform.entity.CourseModule;
import ru.mephi.ozerov.learningplatform.entity.Question;
import ru.mephi.ozerov.learningplatform.entity.QuestionType;
import ru.mephi.ozerov.learningplatform.entity.Quiz;
import ru.mephi.ozerov.learningplatform.exception.BusinessRuleException;
import ru.mephi.ozerov.learningplatform.exception.ConflictException;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;
import ru.mephi.ozerov.learningplatform.repository.CourseModuleRepository;
import ru.mephi.ozerov.learningplatform.repository.QuestionRepository;
import ru.mephi.ozerov.learningplatform.repository.QuizRepository;
import ru.mephi.ozerov.learningplatform.repository.QuizSubmissionRepository;

/** Создание и просмотр тестов: Quiz → Question → AnswerOption сохраняются каскадом одним save(). */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuizService {

    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final CourseModuleRepository moduleRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;

    @Transactional
    public QuizResponse create(Long moduleId, CreateQuizRequest request) {
        CourseModule module = moduleRepository.findRequired(moduleId);
        if (quizRepository.existsByModuleId(moduleId)) {
            throw new ConflictException("У модуля «%s» уже есть тест".formatted(module.getTitle()));
        }
        int passingScore = request.passingScore() != null ? request.passingScore() : Quiz.DEFAULT_PASSING_SCORE;
        Quiz quiz = new Quiz(request.title().trim(), request.description(), request.timeLimitMinutes(), passingScore);
        if (request.questions() != null) {
            request.questions().forEach(q -> quiz.addQuestion(buildQuestion(q)));
        }
        module.setQuiz(quiz);
        quizRepository.save(quiz);
        log.info("Quiz created: id={}, moduleId={}, questions={}", quiz.getId(), moduleId, quiz.getQuestions().size());
        return QuizResponse.from(quiz, quiz.getQuestions(), true);
    }

    /** includeAnswers = false — представление для студента, без отметок правильных вариантов. */
    public QuizResponse get(Long quizId, boolean includeAnswers) {
        Quiz quiz = quizRepository.findRequired(quizId);
        return QuizResponse.from(quiz, questionRepository.findAllWithOptionsByQuizId(quizId), includeAnswers);
    }

    public QuizResponse getByModule(Long moduleId, boolean includeAnswers) {
        Quiz quiz = quizRepository.findByModuleId(moduleId)
                .orElseThrow(() -> new NotFoundException("У модуля id=%d нет теста".formatted(moduleId)));
        return get(quiz.getId(), includeAnswers);
    }

    @Transactional
    public QuizResponse.QuestionResponse addQuestion(Long quizId, QuestionRequest request) {
        Quiz quiz = quizRepository.findRequired(quizId);
        Question question = buildQuestion(request);
        quiz.addQuestion(question);
        questionRepository.save(question);
        log.info("Question added: id={}, quizId={}", question.getId(), quizId);
        return QuizResponse.QuestionResponse.from(question, true);
    }

    @Transactional
    public void delete(Long quizId) {
        Quiz quiz = quizRepository.findRequired(quizId);
        if (quizSubmissionRepository.existsByQuizId(quizId)) {
            throw new ConflictException("Нельзя удалить тест «%s»: его уже проходили студенты".formatted(quiz.getTitle()));
        }
        quiz.getModule().setQuiz(null);
        log.info("Quiz deleted: id={}", quizId);
    }

    private static Question buildQuestion(QuestionRequest request) {
        long correctCount = request.options().stream().filter(AnswerOptionRequest::correct).count();
        if (request.type() == QuestionType.SINGLE_CHOICE && correctCount != 1) {
            throw new BusinessRuleException("У вопроса с одним ответом должен быть ровно один правильный вариант: «%s»"
                    .formatted(request.text()));
        }
        if (request.type() == QuestionType.MULTIPLE_CHOICE && correctCount < 1) {
            throw new BusinessRuleException("У вопроса должен быть хотя бы один правильный вариант: «%s»"
                    .formatted(request.text()));
        }
        Question question = new Question(request.text().trim(), request.type());
        request.options().forEach(o -> question.addOption(new AnswerOption(o.text().trim(), o.correct())));
        return question;
    }
}
