package ru.mephi.ozerov.learningplatform.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.bootstrap-admin")
public record BootstrapAdminSettings(boolean enabled, String name, String email, String password) {
}
