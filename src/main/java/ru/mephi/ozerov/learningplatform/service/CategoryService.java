package ru.mephi.ozerov.learningplatform.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.ozerov.learningplatform.dto.catalog.CategoryRequest;
import ru.mephi.ozerov.learningplatform.dto.catalog.CategoryResponse;
import ru.mephi.ozerov.learningplatform.entity.Category;
import ru.mephi.ozerov.learningplatform.exception.ConflictException;
import ru.mephi.ozerov.learningplatform.repository.CategoryRepository;
import ru.mephi.ozerov.learningplatform.repository.CourseRepository;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CourseRepository courseRepository;

    public List<CategoryResponse> findAll() {
        return categoryRepository.findAllByOrderByNameAsc().stream().map(CategoryResponse::from).toList();
    }

    public CategoryResponse get(Long id) {
        return CategoryResponse.from(categoryRepository.findRequired(id));
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Категория «%s» уже существует".formatted(name));
        }
        Category category = categoryRepository.save(new Category(name, request.description()));
        log.info("Category created: id={}, name='{}'", category.getId(), name);
        return CategoryResponse.from(category);
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = categoryRepository.findRequired(id);
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Категория «%s» уже существует".formatted(name));
        }
        category.setName(name);
        category.setDescription(request.description());
        return CategoryResponse.from(category);
    }

    @Transactional
    public void delete(Long id) {
        Category category = categoryRepository.findRequired(id);
        if (courseRepository.existsByCategoryId(id)) {
            throw new ConflictException("Нельзя удалить категорию «%s»: в ней есть курсы".formatted(category.getName()));
        }
        categoryRepository.delete(category);
        log.info("Category deleted: id={}", id);
    }
}
