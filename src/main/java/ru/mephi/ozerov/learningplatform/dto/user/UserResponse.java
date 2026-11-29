package ru.mephi.ozerov.learningplatform.dto.user;

import java.time.LocalDateTime;
import ru.mephi.ozerov.learningplatform.entity.Profile;
import ru.mephi.ozerov.learningplatform.entity.Role;
import ru.mephi.ozerov.learningplatform.entity.User;

public record UserResponse(
        Long id,
        String name,
        String email,
        Role role,
        LocalDateTime createdAt,
        ProfileResponse profile) {

    public static UserResponse from(User user, Profile profile) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(),
                user.getCreatedAt(), ProfileResponse.from(profile));
    }
}
