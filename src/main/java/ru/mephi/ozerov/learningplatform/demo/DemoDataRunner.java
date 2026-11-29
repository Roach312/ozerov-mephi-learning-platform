package ru.mephi.ozerov.learningplatform.demo;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Загружает демо-данные при старте; отключается свойством app.demo-data.enabled=false. */
@Component
@Order(0)
@ConditionalOnProperty(name = "app.demo-data.enabled", havingValue = "true")
@RequiredArgsConstructor
class DemoDataRunner implements ApplicationRunner {

    private final DemoDataLoader loader;

    @Override
    public void run(ApplicationArguments args) {
        loader.loadIfEmpty();
    }
}
