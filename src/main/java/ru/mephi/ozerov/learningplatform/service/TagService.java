package ru.mephi.ozerov.learningplatform.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import ru.mephi.ozerov.learningplatform.dto.catalog.TagRequest;
import ru.mephi.ozerov.learningplatform.dto.catalog.TagResponse;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.Tag;
import ru.mephi.ozerov.learningplatform.exception.ConflictException;
import ru.mephi.ozerov.learningplatform.repository.TagRepository;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TagService {

    private final TagRepository tagRepository;

    public List<TagResponse> findAll() {
        return tagRepository.findAllByOrderByNameAsc().stream().map(TagResponse::from).toList();
    }

    @Transactional
    public TagResponse create(TagRequest request) {
        String name = request.name().trim();
        if (tagRepository.findByNameIgnoreCase(name).isPresent()) {
            throw new ConflictException("Тег «%s» уже существует".formatted(name));
        }
        return TagResponse.from(tagRepository.save(new Tag(name)));
    }

    /** Находит теги по именам без учёта регистра и создаёт недостающие. */
    @Transactional
    public Set<Tag> resolve(Collection<String> names) {
        Set<Tag> tags = new LinkedHashSet<>();
        if (names == null) {
            return tags;
        }
        for (String raw : names) {
            if (!StringUtils.hasText(raw)) {
                continue;
            }
            String name = raw.trim();
            tags.add(tagRepository.findByNameIgnoreCase(name).orElseGet(() -> tagRepository.save(new Tag(name))));
        }
        return tags;
    }

    /**
     * Строки course_tags принадлежат владеющей стороне связи (Course.tags), поэтому перед удалением
     * тега его нужно убрать из всех курсов — иначе внешний ключ не даст удалить тег.
     */
    @Transactional
    public void delete(Long id) {
        Tag tag = tagRepository.findRequired(id);
        for (Course course : new ArrayList<>(tag.getCourses())) {
            course.removeTag(tag);
        }
        tagRepository.delete(tag);
        log.info("Tag deleted: id={}", id);
    }
}
