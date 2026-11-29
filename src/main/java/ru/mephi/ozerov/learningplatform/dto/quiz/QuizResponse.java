package ru.mephi.ozerov.learningplatform.dto.quiz;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import ru.mephi.ozerov.learningplatform.entity.AnswerOption;
import ru.mephi.ozerov.learningplatform.entity.Question;
import ru.mephi.ozerov.learningplatform.entity.QuestionType;
import ru.mephi.ozerov.learningplatform.entity.Quiz;

/**
 * Тест с вопросами. В режиме студента (includeAnswers = false) признак правильности
 * вариантов не отдаётся, поле correct отсутствует в JSON.
 */
public record QuizResponse(
        Long id,
        Long moduleId,
        String title,
        String description,
        Integer timeLimitMinutes,
        int passingScore,
        List<QuestionResponse> questions) {

    public record QuestionResponse(Long id, String text, QuestionType type, List<OptionResponse> options) {

        public static QuestionResponse from(Question question, boolean includeAnswers) {
            return new QuestionResponse(question.getId(), question.getText(), question.getType(),
                    question.getOptions().stream().map(option -> OptionResponse.from(option, includeAnswers)).toList());
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record OptionResponse(Long id, String text, Boolean correct) {

        static OptionResponse from(AnswerOption option, boolean includeAnswers) {
            return new OptionResponse(option.getId(), option.getText(), includeAnswers ? option.isCorrect() : null);
        }
    }

    public static QuizResponse from(Quiz quiz, List<Question> questions, boolean includeAnswers) {
        return new QuizResponse(quiz.getId(), quiz.getModule().getId(), quiz.getTitle(), quiz.getDescription(),
                quiz.getTimeLimitMinutes(), quiz.getPassingScore(),
                questions.stream().map(question -> QuestionResponse.from(question, includeAnswers)).toList());
    }
}
