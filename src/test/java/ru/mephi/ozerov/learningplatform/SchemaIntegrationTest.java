package ru.mephi.ozerov.learningplatform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.support.AbstractIntegrationTest;

@DisplayName("Схема БД, созданная Hibernate по сущностям")
class SchemaIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("созданы таблицы всех 17 сущностей и две join-таблицы many-to-many")
    void createsTablesForAllEntitiesAndJoinTables() {
        List<String> tables = jdbc.queryForList("""
                select table_name from information_schema.tables
                 where table_schema = 'public' and table_type = 'BASE TABLE'
                """, String.class);

        assertThat(tables).containsExactlyInAnyOrder(
                "users", "profiles", "categories", "tags", "courses", "enrollments",
                "modules", "lessons", "assignments", "submissions",
                "quizzes", "questions", "answer_options", "quiz_submissions", "quiz_answers",
                "course_reviews", "notifications",
                "course_tags", "quiz_answer_options");
    }

    @Test
    @DisplayName("внешние ключи ссылаются на ожидаемые таблицы")
    void foreignKeysReferenceExpectedTables() {
        Set<String> foreignKeys = new HashSet<>(jdbc.queryForList("""
                select kcu.table_name || '.' || kcu.column_name || ' -> ' || ccu.table_name
                  from information_schema.table_constraints tc
                  join information_schema.key_column_usage kcu
                    on kcu.constraint_name = tc.constraint_name and kcu.table_schema = tc.table_schema
                  join information_schema.constraint_column_usage ccu
                    on ccu.constraint_name = tc.constraint_name and ccu.table_schema = tc.table_schema
                 where tc.constraint_type = 'FOREIGN KEY' and tc.table_schema = 'public'
                """, String.class));

        assertThat(foreignKeys).contains(
                "profiles.user_id -> users",
                "courses.teacher_id -> users",
                "courses.category_id -> categories",
                "course_tags.course_id -> courses",
                "course_tags.tag_id -> tags",
                "enrollments.student_id -> users",
                "enrollments.course_id -> courses",
                "modules.course_id -> courses",
                "lessons.module_id -> modules",
                "assignments.lesson_id -> lessons",
                "submissions.assignment_id -> assignments",
                "submissions.student_id -> users",
                "quizzes.module_id -> modules",
                "questions.quiz_id -> quizzes",
                "answer_options.question_id -> questions",
                "quiz_submissions.quiz_id -> quizzes",
                "quiz_submissions.student_id -> users",
                "quiz_answers.quiz_submission_id -> quiz_submissions",
                "quiz_answers.question_id -> questions",
                "quiz_answer_options.quiz_answer_id -> quiz_answers",
                "quiz_answer_options.answer_option_id -> answer_options",
                "course_reviews.course_id -> courses",
                "course_reviews.student_id -> users",
                "notifications.recipient_id -> users");
    }

    @Test
    @DisplayName("профиль удаляется вместе с пользователем на уровне БД (ON DELETE CASCADE)")
    void profileForeignKeyCascadesOnDelete() {
        List<String> rules = jdbc.queryForList("""
                select rc.delete_rule
                  from information_schema.referential_constraints rc
                  join information_schema.key_column_usage kcu
                    on kcu.constraint_name = rc.constraint_name and kcu.table_schema = rc.constraint_schema
                 where kcu.table_name = 'profiles' and kcu.column_name = 'user_id'
                """, String.class);

        assertThat(rules).containsExactly("CASCADE");
    }

    @Test
    @DisplayName("уникальные ограничения защищают бизнес-инварианты")
    void uniqueConstraintsProtectBusinessInvariants() {
        Set<String> uniqueKeys = new HashSet<>(jdbc.queryForList("""
                select tc.table_name || '(' || string_agg(kcu.column_name, ',' order by kcu.ordinal_position) || ')'
                  from information_schema.table_constraints tc
                  join information_schema.key_column_usage kcu
                    on kcu.constraint_name = tc.constraint_name and kcu.table_schema = tc.table_schema
                 where tc.constraint_type = 'UNIQUE' and tc.table_schema = 'public'
                 group by tc.table_name, tc.constraint_name
                """, String.class));

        assertThat(uniqueKeys).contains(
                "users(email)",
                "profiles(user_id)",
                "categories(name)",
                "tags(name)",
                "quizzes(module_id)",
                "enrollments(student_id,course_id)",
                "submissions(assignment_id,student_id)",
                "course_reviews(course_id,student_id)");
    }

    @Test
    @DisplayName("check-ограничение из @Min/@Max не пускает в БД оценку вне 1..5")
    void checkConstraintRejectsInvalidRating() {
        User teacher = data.teacher();
        User student = data.student();
        Course course = data.course(teacher, 0, 0, 0);

        assertThatThrownBy(() -> jdbc.update(
                "insert into course_reviews (course_id, student_id, rating, created_at) values (?, ?, 7, now())",
                course.getId(), student.getId()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("уникальный email не даёт создать двух пользователей с одинаковой почтой")
    void rejectsDuplicateEmail() {
        jdbc.update("""
                insert into users (name, email, role, password_hash, created_at)
                values ('A', 'same@test.local', 'STUDENT', 'hash', now())
                """);

        assertThatThrownBy(() -> jdbc.update("""
                insert into users (name, email, role, password_hash, created_at)
                values ('B', 'same@test.local', 'STUDENT', 'hash', now())
                """))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
