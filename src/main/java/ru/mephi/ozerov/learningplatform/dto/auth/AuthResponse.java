package ru.mephi.ozerov.learningplatform.dto.auth;

import ru.mephi.ozerov.learningplatform.dto.user.UserResponse;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresInSeconds,
        UserResponse user) {
}
