package ru.mephi.ozerov.learningplatform.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.mephi.ozerov.learningplatform.entity.QuizAnswer;
import ru.mephi.ozerov.learningplatform.repository.projection.QuestionStatsRow;

public interface QuizAnswerRepository extends JpaRepository<QuizAnswer, Long> {

    @Query("""
            select new ru.mephi.ozerov.learningplatform.repository.projection.QuestionStatsRow(
                     q.id, q.text, count(qa), sum(case when qa.correct = true then 1 else 0 end))
              from QuizAnswer qa join qa.question q
             where q.quiz.id = :quizId
             group by q.id, q.text
             order by q.id
            """)
    List<QuestionStatsRow> findQuestionStats(Long quizId);
}
