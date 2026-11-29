package ru.mephi.ozerov.learningplatform.dto.user;

import jakarta.validation.constraints.Size;

public record ProfileRequest(
        @Size(max = 2000) String bio,
        @Size(max = 500) String avatarUrl,
        @Size(max = 30) String phone,
        @Size(max = 100) String city) {
}
