package ru.mephi.ozerov.learningplatform.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.mail")
public record MailSettings(boolean enabled, boolean capture, String from) {

    public MailSettings {
        if (from == null || from.isBlank()) {
            from = "noreply@learning-platform.local";
        }
    }
}
