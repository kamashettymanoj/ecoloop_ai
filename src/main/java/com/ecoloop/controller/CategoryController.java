package com.ecoloop.controller;

import com.ecoloop.entity.Category;
import com.ecoloop.exception.BadRequestException;
import com.ecoloop.repository.CategoryRepository;
import com.ecoloop.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Categories")
@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;
    private final CategoryRepository categoryRepository;

    @Operation(summary = "List all material categories (public)")
    @GetMapping
    public List<Category> list() {
        return categoryService.listAll();
    }

    @Operation(summary = "Create a category (admin)")
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public Category create(@Valid @RequestBody CategoryRequest request) {
        if (categoryRepository.findByNameIgnoreCase(request.name()).isPresent()) {
            throw new BadRequestException("Category already exists");
        }
        Category category = new Category();
        category.setName(request.name().trim());
        category.setDescription(request.description());
        return categoryRepository.save(category);
    }

    @Operation(summary = "Update a category (admin)")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Category update(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new com.ecoloop.exception.NotFoundException("Category not found: " + id));
        categoryRepository.findByNameIgnoreCase(request.name()).ifPresent(other -> {
            if (!other.getId().equals(id)) {
                throw new BadRequestException("Category name already in use");
            }
        });
        category.setName(request.name().trim());
        category.setDescription(request.description());
        return categoryRepository.save(category);
    }

    @Operation(summary = "Delete a category (admin)")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        categoryRepository.deleteById(id);
    }

    public record CategoryRequest(
            @NotBlank(message = "Name is required")
            @Size(max = 120)
            String name,
            @Size(max = 500)
            String description
    ) {
    }
}
