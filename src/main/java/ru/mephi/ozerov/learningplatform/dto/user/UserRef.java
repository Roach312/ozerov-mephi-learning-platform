package ru.mephi.ozerov.learningplatform.dto.user;

import ru.mephi.ozerov.learningplatform.entity.User;

/** Краткая ссылка на пользователя внутри других ответов. */
public record UserRef(Long id, String name) {

    public static UserRef from(User user) {
        return user == null ? null : new UserRef(user.getId(), user.getName());
    }
}
