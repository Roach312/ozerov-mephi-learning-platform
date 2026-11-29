package ru.mephi.ozerov.learningplatform.support;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import ru.mephi.ozerov.learningplatform.dto.quiz.AnswerOptionRequest;
import ru.mephi.ozerov.learningplatform.dto.quiz.CreateQuizRequest;
import ru.mephi.ozerov.learningplatform.dto.quiz.QuestionRequest;
import ru.mephi.ozerov.learningplatform.dto.quiz.QuizResponse;
import ru.mephi.ozerov.learningplatform.entity.QuestionType;

/** Типовой тест из двух вопросов и сборка ответов на него. */
public final class QuizFixtures {

    private QuizFixtures() {
    }

    /** Вопрос с одним ответом и вопрос с несколькими ответами; проходной балл — 60%. */
    public static CreateQuizRequest twoQuestionQuiz(String title) {
        return new CreateQuizRequest(title, null, 10, 60, List.of(
                new QuestionRequest("Сколько будет 2 + 2?", QuestionType.SINGLE_CHOICE, List.of(
                        new AnswerOptionRequest("4", true),
                        new AnswerOptionRequest("5", false))),
                new QuestionRequest("Какие числа простые?", QuestionType.MULTIPLE_CHOICE, List.of(
                        new AnswerOptionRequest("2", true),
                        new AnswerOptionRequest("3", true),
                        new AnswerOptionRequest("4", false)))));
    }

    /**
     * Ответы на тест: для i-го вопроса выбираются все правильные варианты, если {@code correct[i]},
     * иначе — первый неправильный. {@code quiz} должен быть получен с includeAnswers = true.
     */
    public static Map<Long, List<Long>> answers(QuizResponse quiz, boolean... correct) {
        Map<Long, List<Long>> answers = new LinkedHashMap<>();
        for (int i = 0; i < correct.length; i++) {
            QuizResponse.QuestionResponse question = quiz.questions().get(i);
            boolean wantCorrect = correct[i];
            List<Long> chosen = question.options().stream()
                    .filter(o -> o.correct() == wantCorrect)
                    .map(QuizResponse.OptionResponse::id)
                    .limit(wantCorrect ? Long.MAX_VALUE : 1)
                    .toList();
            answers.put(question.id(), chosen);
        }
        return answers;
    }
}
