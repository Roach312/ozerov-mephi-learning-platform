package ru.mephi.ozerov.learningplatform.support;

import jakarta.persistence.EntityManagerFactory;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import ru.mephi.ozerov.learningplatform.repository.CategoryRepository;
import ru.mephi.ozerov.learningplatform.repository.CourseRepository;
import ru.mephi.ozerov.learningplatform.repository.EnrollmentRepository;
import ru.mephi.ozerov.learningplatform.repository.UserRepository;

/**
 * Настоящий PostgreSQL в Docker на всё время жизни тестового контекста. {@link ServiceConnection}
 * сам прописывает spring.datasource.* — тесты работают с той же СУБД, что и приложение.
 */
@TestConfiguration(proxyBeanMethods = false)
public class IntegrationTestConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(DockerImageName.parse("postgres:17-alpine"));
    }

    @Bean
    DatabaseCleaner databaseCleaner(JdbcTemplate jdbcTemplate) {
        return new DatabaseCleaner(jdbcTemplate);
    }

    @Bean
    QueryCounter queryCounter(EntityManagerFactory entityManagerFactory) {
        return new QueryCounter(entityManagerFactory);
    }

    @Bean
    TestDataFactory testDataFactory(UserRepository userRepository,
                                    CategoryRepository categoryRepository,
                                    CourseRepository courseRepository,
                                    EnrollmentRepository enrollmentRepository,
                                    PasswordEncoder passwordEncoder) {
        return new TestDataFactory(userRepository, categoryRepository, courseRepository, enrollmentRepository,
                passwordEncoder);
    }
}
