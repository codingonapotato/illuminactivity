package com.codingonapotato.illuminactivity.category;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.codingonapotato.illuminactivity.category.dto.CategoryDTO;
import com.codingonapotato.illuminactivity.category.dto.CreateCategoryDTO;
import com.codingonapotato.illuminactivity.category.dto.UpdateCategoryDTO;
import com.codingonapotato.illuminactivity.category.exception.DuplicateCategoryException;
import com.codingonapotato.illuminactivity.rest.dto.CreatedDTO;
import com.codingonapotato.illuminactivity.rest.exception.ResourceNotFoundException;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/categories")
public class CategoryController {
    private static final String RESOURCE_NAME = "Category";

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<CategoryDTO> getCategories() {
        return categoryService.getCategories().stream().map(CategoryDTO::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedDTO createCategory(@Valid @RequestBody CreateCategoryDTO request) {
        requireUnusedName(request.name());
        return new CreatedDTO(categoryService.createCategory(request.name(), request.colour()).toString());
    }

    @PatchMapping("/{id}")
    public void updateCategory(@PathVariable UUID id, @RequestBody UpdateCategoryDTO update) {
        Category category = categoryService.findById(id)
            .filter(candidate -> candidate.getDeletedAt() == null)
            .orElseThrow(() -> new ResourceNotFoundException(RESOURCE_NAME));
        String name = Objects.requireNonNullElse(update.name(), category.getName());
        String colour = Objects.requireNonNullElse(update.colour(), category.getColour());

        if (!name.equals(category.getName()))
            requireUnusedName(name);
        categoryService.editCategory(category, name, colour);
    }

    @DeleteMapping("/{id}")
    public void deleteCategory(@PathVariable UUID id) {
        Category category = categoryService.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException(RESOURCE_NAME));
        categoryService.deleteCategory(category);
    }

    /**
     * CategoryService reactivates a soft-deleted category when its name is reused, whereas clients expect an error
     */
    private void requireUnusedName(String name) {
        if (categoryService.categoryNameExists(name))
            throw new DuplicateCategoryException(name);
    }
}
