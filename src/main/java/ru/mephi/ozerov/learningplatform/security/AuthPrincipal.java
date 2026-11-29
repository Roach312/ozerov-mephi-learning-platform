package ru.mephi.ozerov.learningplatform.security;

import ru.mephi.ozerov.learningplatform.entity.Role;

/** Текущий пользователь запроса. Не JPA-сущность: в контекст безопасности прокси не кладём. */
public record AuthPrincipal(Long id, String email, Role role) {
}
