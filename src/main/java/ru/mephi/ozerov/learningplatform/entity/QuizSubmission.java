package ru.mephi.ozerov.learningplatform.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Попытка прохождения теста студентом. Допускается несколько попыток. */
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "quiz_submissions", indexes = {
        @Index(name = "idx_quiz_submissions_quiz", columnList = "quiz_id"),
        @Index(name = "idx_quiz_submissions_student", columnList = "student_id")
})
public class QuizSubmission extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    /** Количество правильно отвеченных вопросов. */
    @Column(nullable = false)
    private int score;

    /** Количество вопросов в тесте на момент прохождения. */
    @Column(nullable = false)
    private int maxScore;

    @Column(nullable = false)
    private boolean passed;

    @Column(nullable = false)
    private LocalDateTime takenAt;

    @OneToMany(mappedBy = "quizSubmission", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<QuizAnswer> answers = new ArrayList<>();

    public QuizSubmission(Quiz quiz, User student, LocalDateTime takenAt) {
        this.quiz = quiz;
        this.student = student;
        this.takenAt = takenAt;
    }

    public void addAnswer(QuizAnswer answer) {
        answers.add(answer);
        answer.setQuizSubmission(this);
    }

    public double getPercentage() {
        return maxScore == 0 ? 0 : score * 100.0 / maxScore;
    }
}
