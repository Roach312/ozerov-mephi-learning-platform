package ru.mephi.ozerov.learningplatform.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import ru.mephi.ozerov.learningplatform.entity.AnswerOption;
import ru.mephi.ozerov.learningplatform.entity.BaseEntity;
import ru.mephi.ozerov.learningplatform.entity.Question;
import ru.mephi.ozerov.learningplatform.entity.QuestionType;
import ru.mephi.ozerov.learningplatform.exception.BusinessRuleException;

/**
 * Проверка ответов на тест без обращения к БД. Вопрос засчитывается, только если выбранные
 * варианты в точности совпадают с правильными; вопрос без ответа — неверный.
 */
@Component
public class QuizGrader {

    public record QuestionResult(Question question, Set<AnswerOption> selectedOptions, boolean correct) {
    }

    public record Result(List<QuestionResult> questions) {

        public int score() {
            return (int) questions.stream().filter(QuestionResult::correct).count();
        }

        public int maxScore() {
            return questions.size();
        }

        public double percentage() {
            return maxScore() == 0 ? 0 : score() * 100.0 / maxScore();
        }
    }

    public Result grade(List<Question> questions, Map<Long, ? extends Collection<Long>> answers) {
        Map<Long, ? extends Collection<Long>> safeAnswers = answers == null ? Map.of() : answers;
        Set<Long> questionIds = questions.stream().map(BaseEntity::getId).collect(Collectors.toSet());
        for (Long answeredQuestionId : safeAnswers.keySet()) {
            if (!questionIds.contains(answeredQuestionId)) {
                throw new BusinessRuleException("Вопрос id=%d не относится к этому тесту".formatted(answeredQuestionId));
            }
        }

        List<QuestionResult> results = new ArrayList<>();
        for (Question question : questions) {
            Set<AnswerOption> selected = resolveSelected(question, safeAnswers.get(question.getId()));
            Set<AnswerOption> correctOptions = question.getOptions().stream()
                    .filter(AnswerOption::isCorrect)
                    .collect(Collectors.toSet());
            boolean correct = !selected.isEmpty() && selected.equals(correctOptions);
            results.add(new QuestionResult(question, selected, correct));
        }
        return new Result(results);
    }

    private static Set<AnswerOption> resolveSelected(Question question, Collection<Long> selectedIds) {
        if (selectedIds == null) {
            return Set.of();
        }
        Set<Long> ids = selectedIds.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        if (question.getType() == QuestionType.SINGLE_CHOICE && ids.size() > 1) {
            throw new BusinessRuleException("В вопросе «%s» можно выбрать только один вариант".formatted(question.getText()));
        }
        Map<Long, AnswerOption> options = question.getOptions().stream()
                .collect(Collectors.toMap(BaseEntity::getId, Function.identity()));
        Set<AnswerOption> selected = new HashSet<>();
        for (Long id : ids) {
            AnswerOption option = options.get(id);
            if (option == null) {
                throw new BusinessRuleException("Вариант id=%d не относится к вопросу id=%d".formatted(id, question.getId()));
            }
            selected.add(option);
        }
        return selected;
    }
}
