package ru.mephi.ozerov.learningplatform.service;

import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.ozerov.learningplatform.dto.quiz.QuizResultResponse;
import ru.mephi.ozerov.learningplatform.dto.quiz.TakeQuizRequest;
import ru.mephi.ozerov.learningplatform.entity.Question;
import ru.mephi.ozerov.learningplatform.entity.Quiz;
import ru.mephi.ozerov.learningplatform.entity.QuizAnswer;
import ru.mephi.ozerov.learningplatform.entity.QuizSubmission;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.exception.BusinessRuleException;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;
import ru.mephi.ozerov.learningplatform.repository.CourseRepository;
import ru.mephi.ozerov.learningplatform.repository.QuestionRepository;
import ru.mephi.ozerov.learningplatform.repository.QuizRepository;
import ru.mephi.ozerov.learningplatform.repository.QuizSubmissionRepository;
import ru.mephi.ozerov.learningplatform.repository.UserRepository;

/** Прохождение тестов студентами и просмотр результатов. */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuizAttemptService {

    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final ParticipantGuard participants;
    private final QuizGrader grader;

    /** Проверяет ответы, сохраняет попытку с баллом и выбранными вариантами (QuizAnswer — каскадом). */
    @Transactional
    public QuizResultResponse takeQuiz(Long quizId, TakeQuizRequest request) {
        Quiz quiz = quizRepository.findRequired(quizId);
        User student = participants.requireStudent(request.studentId());
        participants.requireEnrolled(student, quiz.getModule().getCourse());
        List<Question> questions = questionRepository.findAllWithOptionsByQuizId(quizId);
        if (questions.isEmpty()) {
            throw new BusinessRuleException("В тесте «%s» пока нет вопросов".formatted(quiz.getTitle()));
        }

        QuizGrader.Result result = grader.grade(questions, request.answers());
        QuizSubmission submission = new QuizSubmission(quiz, student, LocalDateTime.now());
        submission.setScore(result.score());
        submission.setMaxScore(result.maxScore());
        submission.setPassed(result.percentage() >= quiz.getPassingScore());
        result.questions().forEach(r -> submission.addAnswer(new QuizAnswer(r.question(), r.selectedOptions(), r.correct())));
        quizSubmissionRepository.save(submission);

        log.info("Quiz taken: quizId={}, studentId={}, score={}/{}, passed={}",
                quizId, student.getId(), result.score(), result.maxScore(), submission.isPassed());
        return QuizResultResponse.from(submission);
    }

    public List<QuizResultResponse> findByStudent(Long studentId) {
        if (!userRepository.existsById(studentId)) {
            throw NotFoundException.of("пользователь", studentId);
        }
        return quizSubmissionRepository.findByStudentIdOrderByTakenAtDesc(studentId).stream()
                .map(QuizResultResponse::from)
                .toList();
    }

    public List<QuizResultResponse> findByQuiz(Long quizId) {
        if (!quizRepository.existsById(quizId)) {
            throw NotFoundException.of("тест", quizId);
        }
        return quizSubmissionRepository.findByQuizIdOrderByTakenAtDesc(quizId).stream()
                .map(QuizResultResponse::from)
                .toList();
    }

    public List<QuizResultResponse> findByCourse(Long courseId) {
        if (!courseRepository.existsById(courseId)) {
            throw NotFoundException.of("курс", courseId);
        }
        return quizSubmissionRepository.findByQuiz_Module_Course_IdOrderByTakenAtDesc(courseId).stream()
                .map(QuizResultResponse::from)
                .toList();
    }
}
