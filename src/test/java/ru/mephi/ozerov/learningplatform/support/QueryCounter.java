package ru.mephi.ozerov.learningplatform.support;

import jakarta.persistence.EntityManagerFactory;
import java.util.function.Supplier;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;

/** Считает SQL-запросы, выполненные Hibernate внутри переданного действия. */
public class QueryCounter {

    private final Statistics statistics;

    public QueryCounter(EntityManagerFactory entityManagerFactory) {
        this.statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
    }

    public <T> Counted<T> count(Supplier<T> action) {
        statistics.clear();
        T result = action.get();
        return new Counted<>(result, statistics.getPrepareStatementCount());
    }

    public record Counted<T>(T result, long queries) {
    }
}
