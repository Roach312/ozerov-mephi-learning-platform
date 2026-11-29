package ru.mephi.ozerov.learningplatform.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;
import ru.mephi.ozerov.learningplatform.mail.EmailNotifier;

/**
 * Общая база интеграционных тестов. Все наследники используют один Spring-контекст
 * (и один контейнер PostgreSQL) благодаря кешированию контекстов.
 *
 * <p>Тесты намеренно НЕ помечены {@code @Transactional}: иначе вся проверка шла бы внутри одной
 * сессии Hibernate, и ни каскады при flush, ни LazyInitializationException не были бы видны.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(IntegrationTestConfiguration.class)
public abstract class AbstractIntegrationTest {

    @Autowired
    protected DatabaseCleaner databaseCleaner;

    @Autowired
    protected TestDataFactory data;

    @Autowired
    protected TransactionTemplate transactionTemplate;

    @Autowired
    protected EmailNotifier emailNotifier;

    @BeforeEach
    void cleanDatabase() {
        databaseCleaner.clean();
        emailNotifier.clear();
    }
}
