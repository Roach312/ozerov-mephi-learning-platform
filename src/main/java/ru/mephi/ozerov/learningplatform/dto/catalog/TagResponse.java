package ru.mephi.ozerov.learningplatform.dto.catalog;

import ru.mephi.ozerov.learningplatform.entity.Tag;

public record TagResponse(Long id, String name) {

    public static TagResponse from(Tag tag) {
        return new TagResponse(tag.getId(), tag.getName());
    }
}
