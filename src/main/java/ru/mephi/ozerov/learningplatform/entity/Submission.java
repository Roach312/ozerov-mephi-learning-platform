package ru.mephi.ozerov.learningplatform.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Min;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Решение студента по заданию. Одно решение на пару (задание, студент) — гарантируется уникальным ключом. */
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "submissions",
        uniqueConstraints = @UniqueConstraint(name = "uk_submission_assignment_student", columnNames = {"assignment_id", "student_id"}),
        indexes = @Index(name = "idx_submissions_student", columnList = "student_id"))
public class Submission extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignment_id", nullable = false)
    private Assignment assignment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @Column(nullable = false)
    private LocalDateTime submittedAt;

    @Column(nullable = false)
    private boolean late;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SubmissionStatus status = SubmissionStatus.SUBMITTED;

    @Min(0)
    private Integer score;

    @Column(columnDefinition = "text")
    private String feedback;

    private LocalDateTime gradedAt;

    public Submission(Assignment assignment, User student, String content, LocalDateTime submittedAt) {
        this.assignment = assignment;
        this.student = student;
        this.content = content;
        this.submittedAt = submittedAt;
        this.late = assignment.getDueDate() != null && submittedAt.isAfter(assignment.getDueDate());
    }

    public void grade(int score, String feedback, LocalDateTime gradedAt) {
        this.score = score;
        this.feedback = feedback;
        this.gradedAt = gradedAt;
        this.status = SubmissionStatus.GRADED;
    }
}
