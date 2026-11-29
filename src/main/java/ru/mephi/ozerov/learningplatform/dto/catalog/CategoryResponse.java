package ru.mephi.ozerov.learningplatform.dto.catalog;

import ru.mephi.ozerov.learningplatform.entity.Category;

public record CategoryResponse(Long id, String name, String description) {

    public static CategoryResponse from(Category category) {
        return category == null ? null : new CategoryResponse(category.getId(), category.getName(), category.getDescription());
    }
}
