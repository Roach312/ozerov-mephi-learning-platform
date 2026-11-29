package ru.mephi.ozerov.learningplatform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.mephi.ozerov.learningplatform.dto.quiz.AnswerOptionRequest;
import ru.mephi.ozerov.learningplatform.dto.quiz.CreateQuizRequest;
import ru.mephi.ozerov.learningplatform.dto.quiz.QuestionRequest;
import ru.mephi.ozerov.learningplatform.dto.quiz.QuizResponse;
import ru.mephi.ozerov.learningplatform.dto.quiz.QuizResultResponse;
import ru.mephi.ozerov.learningplatform.dto.quiz.TakeQuizRequest;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.QuestionType;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.exception.BusinessRuleException;
import ru.mephi.ozerov.learningplatform.exception.ConflictException;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;
import ru.mephi.ozerov.learningplatform.service.QuizAttemptService;
import ru.mephi.ozerov.learningplatform.service.QuizService;
import ru.mephi.ozerov.learningplatform.support.AbstractIntegrationTest;
import ru.mephi.ozerov.learningplatform.support.QuizFixtures;

@DisplayName("Тесты (квизы): создание, прохождение с автопроверкой, результаты")
class QuizWorkflowIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private QuizService quizService;

    @Autowired
    private QuizAttemptService attemptService;

    @Autowired
    private JdbcTemplate jdbc;

    private User student;
    private Course course;
    private Long moduleId;
    private QuizResponse quiz;

    @BeforeEach
    void setUpQuiz() {
        student = data.student();
        course = data.course(data.teacher(), 2, 0, 0);
        moduleId = course.getModules().get(0).getId();
        data.enroll(student, course);
        quiz = quizService.create(moduleId, QuizFixtures.twoQuestionQuiz("Контрольный тест"));
    }

    @Test
    @DisplayName("тест создаётся вместе с вопросами и вариантами; студент не видит правильные ответы")
    void createdQuizHidesAnswersFromStudents() {
        assertThat(quiz.questions()).hasSize(2);
        assertThat(count("answer_options")).isEqualTo(5);

        QuizResponse teacherView = quizService.getByModule(moduleId, true);
        QuizResponse studentView = quizService.get(quiz.id(), false);

        assertThat(teacherView.questions().get(0).options()).extracting(QuizResponse.OptionResponse::correct)
                .containsExactly(true, false);
        assertThat(studentView.questions()).flatExtracting(QuizResponse.QuestionResponse::options)
                .extracting(QuizResponse.OptionResponse::correct)
                .containsOnlyNulls();
    }

    @Test
    @DisplayName("все ответы верны → 2 из 2, 100%, тест сдан; выбранные варианты сохранены")
    void allCorrectAnswersPass() {
        QuizResultResponse result = take(true, true);

        assertThat(result.score()).isEqualTo(2);
        assertThat(result.maxScore()).isEqualTo(2);
        assertThat(result.percentage()).isEqualTo(100.0);
        assertThat(result.passed()).isTrue();
        assertThat(count("quiz_answers")).isEqualTo(2);
        assertThat(count("quiz_answer_options")).isEqualTo(3);
    }

    @Test
    @DisplayName("частично верно → 50% ниже проходного 60%; вопрос без ответа считается неверным")
    void partialAnswersFail() {
        QuizResultResponse wrongSecond = take(true, false);
        QuizResultResponse onlyFirstAnswered = take(true);

        assertThat(wrongSecond.score()).isEqualTo(1);
        assertThat(wrongSecond.percentage()).isEqualTo(50.0);
        assertThat(wrongSecond.passed()).isFalse();
        assertThat(onlyFirstAnswered.score()).isEqualTo(1);
        assertThat(onlyFirstAnswered.passed()).isFalse();
    }

    @Test
    @DisplayName("в вопросе с несколькими ответами нужны все правильные варианты, частичный выбор не засчитывается")
    void multipleChoiceRequiresExactMatch() {
        QuizResponse.QuestionResponse multiple = quiz.questions().get(1);
        Long onlyOneOfTwoCorrect = multiple.options().get(0).id();
        Map<Long, List<Long>> answers = QuizFixtures.answers(quiz, true, true);
        answers.put(multiple.id(), List.of(onlyOneOfTwoCorrect));

        QuizResultResponse result = attemptService.takeQuiz(quiz.id(), new TakeQuizRequest(student.getId(), answers));

        assertThat(result.score()).isEqualTo(1);
    }

    @Test
    @DisplayName("некорректные ответы отклоняются: чужой вопрос, чужой вариант, два варианта в одиночном вопросе")
    void invalidAnswersAreRejected() {
        QuizResponse.QuestionResponse single = quiz.questions().get(0);
        QuizResponse.QuestionResponse multiple = quiz.questions().get(1);

        assertThatThrownBy(() -> takeRaw(Map.of(999_999L, List.of(1L))))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("не относится к этому тесту");
        assertThatThrownBy(() -> takeRaw(Map.of(single.id(), List.of(multiple.options().get(0).id()))))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("не относится к вопросу");
        assertThatThrownBy(() -> takeRaw(Map.of(single.id(),
                single.options().stream().map(QuizResponse.OptionResponse::id).toList())))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("только один вариант");
        assertThat(count("quiz_submissions")).isZero();
    }

    @Test
    @DisplayName("пройти тест может только студент, записанный на курс")
    void onlyEnrolledStudentCanTakeQuiz() {
        User outsider = data.student();

        assertThatThrownBy(() -> attemptService.takeQuiz(quiz.id(),
                new TakeQuizRequest(outsider.getId(), QuizFixtures.answers(quiz, true, true))))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("не записан");
        assertThatThrownBy(() -> attemptService.takeQuiz(999_999L,
                new TakeQuizRequest(student.getId(), Map.of())))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("проверка при создании: число правильных вариантов и один тест на модуль")
    void quizCreationValidation() {
        Long secondModule = course.getModules().get(1).getId();
        CreateQuizRequest twoCorrectInSingle = new CreateQuizRequest("Плохой тест", null, null, null, List.of(
                new QuestionRequest("Вопрос", QuestionType.SINGLE_CHOICE, List.of(
                        new AnswerOptionRequest("A", true), new AnswerOptionRequest("B", true)))));
        CreateQuizRequest noCorrectInMultiple = new CreateQuizRequest("Плохой тест", null, null, null, List.of(
                new QuestionRequest("Вопрос", QuestionType.MULTIPLE_CHOICE, List.of(
                        new AnswerOptionRequest("A", false), new AnswerOptionRequest("B", false)))));

        assertThatThrownBy(() -> quizService.create(secondModule, twoCorrectInSingle))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("ровно один");
        assertThatThrownBy(() -> quizService.create(secondModule, noCorrectInMultiple))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("хотя бы один");
        assertThatThrownBy(() -> quizService.create(moduleId, QuizFixtures.twoQuestionQuiz("Второй")))
                .isInstanceOf(ConflictException.class);
        assertThat(count("quizzes")).isEqualTo(1);
    }

    @Test
    @DisplayName("тест без вопросов пройти нельзя; добавленный вопрос сразу участвует в проверке")
    void questionsCanBeAddedLater() {
        Long secondModule = course.getModules().get(1).getId();
        QuizResponse empty = quizService.create(secondModule, new CreateQuizRequest("Пустой", null, null, null, null));

        assertThat(empty.passingScore()).isEqualTo(60);
        assertThatThrownBy(() -> attemptService.takeQuiz(empty.id(), new TakeQuizRequest(student.getId(), Map.of())))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("нет вопросов");

        QuizResponse.QuestionResponse added = quizService.addQuestion(empty.id(),
                new QuestionRequest("Да?", QuestionType.SINGLE_CHOICE, List.of(
                        new AnswerOptionRequest("Да", true), new AnswerOptionRequest("Нет", false))));
        QuizResultResponse result = attemptService.takeQuiz(empty.id(), new TakeQuizRequest(student.getId(),
                Map.of(added.id(), List.of(added.options().get(0).id()))));

        assertThat(result.passed()).isTrue();
    }

    @Test
    @DisplayName("результаты доступны по студенту, тесту и курсу; попыток может быть несколько")
    void resultsByStudentQuizAndCourse() {
        take(false, false);
        take(true, true);
        User other = data.student();
        data.enroll(other, course);
        attemptService.takeQuiz(quiz.id(), new TakeQuizRequest(other.getId(), QuizFixtures.answers(quiz, true, false)));

        assertThat(attemptService.findByStudent(student.getId())).extracting(QuizResultResponse::score)
                .containsExactly(2, 0);
        assertThat(attemptService.findByQuiz(quiz.id())).hasSize(3);
        assertThat(attemptService.findByCourse(course.getId())).hasSize(3)
                .allSatisfy(r -> assertThat(r.quizTitle()).isEqualTo("Контрольный тест"));
        assertThat(attemptService.findByCourse(data.course(data.teacher(), 0, 0, 0).getId())).isEmpty();
    }

    @Test
    @DisplayName("тест с попытками удалить нельзя; без попыток удаляется вместе с вопросами и вариантами")
    void deleteQuizRules() {
        take(true, true);
        assertThatThrownBy(() -> quizService.delete(quiz.id())).isInstanceOf(ConflictException.class);

        Long secondModule = course.getModules().get(1).getId();
        QuizResponse unused = quizService.create(secondModule, QuizFixtures.twoQuestionQuiz("Без попыток"));
        quizService.delete(unused.id());

        assertThat(count("quizzes")).isEqualTo(1);
        assertThat(count("questions")).isEqualTo(2);
        assertThat(count("answer_options")).isEqualTo(5);
        assertThatThrownBy(() -> quizService.getByModule(secondModule, false)).isInstanceOf(NotFoundException.class);
    }

    private QuizResultResponse take(boolean... correct) {
        return takeRaw(QuizFixtures.answers(quiz, correct));
    }

    private QuizResultResponse takeRaw(Map<Long, List<Long>> answers) {
        return attemptService.takeQuiz(quiz.id(), new TakeQuizRequest(student.getId(), answers));
    }

    private long count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Long.class);
    }
}
