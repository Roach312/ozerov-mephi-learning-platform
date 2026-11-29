package ru.mephi.ozerov.learningplatform.dto.content;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UpdateModuleRequest(
        @NotBlank @Size(max = 200) String title,
        String description,
        @NotNull @Positive Integer orderIndex) {
}
