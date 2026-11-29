package ru.mephi.ozerov.learningplatform.dto.user;

import ru.mephi.ozerov.learningplatform.entity.Profile;

public record ProfileResponse(String bio, String avatarUrl, String phone, String city) {

    public static ProfileResponse from(Profile profile) {
        if (profile == null) {
            return null;
        }
        return new ProfileResponse(profile.getBio(), profile.getAvatarUrl(), profile.getPhone(), profile.getCity());
    }
}
