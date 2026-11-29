package ru.mephi.ozerov.learningplatform.dto.course;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import ru.mephi.ozerov.learningplatform.dto.content.CreateModuleRequest;

/** Курс можно создать сразу со структурой «модули → уроки» (сохранится каскадом) или пустым. */
public record CreateCourseRequest(
        @NotBlank @Size(max = 200) String title,
        String description,
        @NotNull Long teacherId,
        Long categoryId,
        @Positive Integer durationHours,
        LocalDate startDate,
        Set<@NotBlank @Size(max = 50) String> tags,
        List<@Valid CreateModuleRequest> modules) {
}
