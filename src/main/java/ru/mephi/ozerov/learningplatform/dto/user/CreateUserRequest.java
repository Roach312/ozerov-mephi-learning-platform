package ru.mephi.ozerov.learningplatform.dto.user;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ru.mephi.ozerov.learningplatform.entity.Role;

public record CreateUserRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 150) String email,
        @NotNull Role role,
        @NotBlank @Size(min = 8, max = 72, message = "Пароль должен быть от 8 до 72 символов") String password,
        @Valid ProfileRequest profile) {
}
