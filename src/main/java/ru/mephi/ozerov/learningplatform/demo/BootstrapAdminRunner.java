package ru.mephi.ozerov.learningplatform.demo;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import ru.mephi.ozerov.learningplatform.config.BootstrapAdminSettings;
import ru.mephi.ozerov.learningplatform.dto.user.CreateUserRequest;
import ru.mephi.ozerov.learningplatform.entity.Role;
import ru.mephi.ozerov.learningplatform.repository.UserRepository;
import ru.mephi.ozerov.learningplatform.service.UserService;

/**
 * Создаёт администратора, если такого email ещё нет.
 * Запускается после демо-данных: при включённом demo-data администратор уже создан загрузчиком.
 */
@Slf4j
@Component
@Order(100)
@ConditionalOnProperty(name = "app.bootstrap-admin.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class BootstrapAdminRunner implements ApplicationRunner {

    private final BootstrapAdminSettings settings;
    private final UserRepository userRepository;
    private final UserService userService;

    @Override
    public void run(ApplicationArguments args) {
        if (settings.email() == null || settings.email().isBlank()) {
            return;
        }
        if (settings.password() == null || settings.password().length() < 8) {
            throw new IllegalStateException("app.bootstrap-admin.password должен быть не короче 8 символов");
        }
        if (userRepository.existsByEmailIgnoreCase(settings.email())) {
            return;
        }
        userService.create(new CreateUserRequest(settings.name(), settings.email(), Role.ADMIN, settings.password(), null));
        log.info("Bootstrap admin created: {}", settings.email());
    }
}
