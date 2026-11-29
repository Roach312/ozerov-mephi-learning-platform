package ru.mephi.ozerov.learningplatform.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.mephi.ozerov.learningplatform.dto.catalog.CategoryRequest;
import ru.mephi.ozerov.learningplatform.dto.catalog.CategoryResponse;
import ru.mephi.ozerov.learningplatform.dto.catalog.TagRequest;
import ru.mephi.ozerov.learningplatform.dto.catalog.TagResponse;
import ru.mephi.ozerov.learningplatform.security.AccessGuard;
import ru.mephi.ozerov.learningplatform.service.CategoryService;
import ru.mephi.ozerov.learningplatform.service.TagService;

@Tag(name = "Категории и теги")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CatalogController {

    private final CategoryService categoryService;
    private final TagService tagService;
    private final AccessGuard access;

    @Operation(summary = "Все категории")
    @GetMapping("/categories")
    public List<CategoryResponse> categories() {
        return categoryService.findAll();
    }

    @Operation(summary = "Категория по id")
    @GetMapping("/categories/{id}")
    public CategoryResponse category(@PathVariable Long id) {
        return categoryService.get(id);
    }

    @Operation(summary = "Создать категорию")
    @PostMapping("/categories")
    public ResponseEntity<CategoryResponse> createCategory(@Valid @RequestBody CategoryRequest request) {
        access.requireStaff();
        CategoryResponse category = categoryService.create(request);
        return ResponseEntity.created(URI.create("/api/categories/" + category.id())).body(category);
    }

    @Operation(summary = "Переименовать категорию")
    @PutMapping("/categories/{id}")
    public CategoryResponse updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        access.requireStaff();
        return categoryService.update(id, request);
    }

    @Operation(summary = "Удалить категорию (только пустую)")
    @DeleteMapping("/categories/{id}")
    public ResponseEntity<Void> deleteCategory(@PathVariable Long id) {
        access.requireAdmin();
        categoryService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Все теги")
    @GetMapping("/tags")
    public List<TagResponse> tags() {
        return tagService.findAll();
    }

    @Operation(summary = "Создать тег")
    @PostMapping("/tags")
    public ResponseEntity<TagResponse> createTag(@Valid @RequestBody TagRequest request) {
        access.requireStaff();
        TagResponse tag = tagService.create(request);
        return ResponseEntity.created(URI.create("/api/tags/" + tag.id())).body(tag);
    }

    @Operation(summary = "Удалить тег (снимается со всех курсов)")
    @DeleteMapping("/tags/{id}")
    public ResponseEntity<Void> deleteTag(@PathVariable Long id) {
        access.requireAdmin();
        tagService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
