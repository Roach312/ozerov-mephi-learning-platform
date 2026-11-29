package ru.mephi.ozerov.learningplatform.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Самостоятельная регистрация всегда создаёт студента. Преподавателей заводит администратор. */
public record RegisterRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(min = 8, max = 72, message = "Пароль должен быть от 8 до 72 символов") String password) {
}
