package ru.mephi.ozerov.learningplatform.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.jwt")
public record JwtSettings(String secret, long expirationHours) {
}
