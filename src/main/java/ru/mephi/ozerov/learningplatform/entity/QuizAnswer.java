package ru.mephi.ozerov.learningplatform.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Ответ студента на один вопрос в рамках попытки. Выбранные варианты — однонаправленная
 * связь «многие ко многим» с {@link AnswerOption} через таблицу quiz_answer_options.
 */
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "quiz_answers", indexes = @Index(name = "idx_quiz_answers_submission", columnList = "quiz_submission_id"))
public class QuizAnswer extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_submission_id", nullable = false)
    private QuizSubmission quizSubmission;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "quiz_answer_options",
            joinColumns = @JoinColumn(name = "quiz_answer_id"),
            inverseJoinColumns = @JoinColumn(name = "answer_option_id"))
    private Set<AnswerOption> selectedOptions = new HashSet<>();

    @Column(name = "is_correct", nullable = false)
    private boolean correct;

    public QuizAnswer(Question question, Set<AnswerOption> selectedOptions, boolean correct) {
        this.question = question;
        this.selectedOptions = new HashSet<>(selectedOptions);
        this.correct = correct;
    }
}
