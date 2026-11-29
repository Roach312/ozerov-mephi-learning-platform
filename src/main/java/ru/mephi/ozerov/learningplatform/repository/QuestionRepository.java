package ru.mephi.ozerov.learningplatform.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.mephi.ozerov.learningplatform.entity.Question;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    @Query("select q from Question q left join fetch q.options where q.quiz.id = :quizId order by q.id")
    List<Question> findAllWithOptionsByQuizId(Long quizId);

    long countByQuizId(Long quizId);
}
