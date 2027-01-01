package com.codingonapotato.illuminactivity.category;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.codingonapotato.illuminactivity.category.exception.DuplicateCategoryException;

@Service
@Transactional (readOnly = true) 
public class CategoryServiceImpl implements CategoryService {
    private CategoryRepository categoryRepository;
    
    public CategoryServiceImpl(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    public List<Category> getCategories() {
        return categoryRepository.findAll().stream().filter(category -> category.getDeletedAt() == null).toList();
    }

    @Override
    public boolean categoryNameExists(String name) {
        return categoryRepository.existsByName(name);
    }

    @Override
    @Transactional
    public UUID createCategory(String name, String color) {
        Category category;
        if (activeCategoryExists(name))
            throw new DuplicateCategoryException(name);
        else if (categoryRepository.existsByName(name)) {
            category = categoryRepository.findByName(name).get();
            category.setDeletedAt(null);
            category.setColour(color);
        } else {
            category = new Category(name, color);
        }
        return categoryRepository.save(category).getId();
    }

    @Override
    @Transactional 
    public void editCategory(Category target, String newName, String newColor) {
        Category.validateInput(newName, newColor);
        boolean nameChangeRequired = !target.getName().equals(newName);
        Optional<Category> nameHolder = nameChangeRequired ? categoryRepository.findByName(newName) : Optional.empty();

        if (nameHolder.isEmpty()) {
            target.setName(newName);
            target.setColour(newColor);
            target.setDeletedAt(null);
            categoryRepository.save(target);
            return;
        }
    
        Category category = nameHolder.get();
        if (category.getDeletedAt() == null)
            throw new DuplicateCategoryException(newName);

        category.setColour(newColor);
        category.setDeletedAt(null);
        categoryRepository.save(category);
        deleteCategory(target);
    }

    @Override
    @Transactional 
    public void deleteCategory(Category target) {
        if (target.getDeletedAt() != null) return;

        Instant deletionTime = Instant.now();
        target.setDeletedAt(deletionTime);
        categoryRepository.save(target);
    }

    @Override
    public Optional<Category> findById(UUID id) {
        return categoryRepository.findById(id);
    }

    private boolean activeCategoryExists(String name) {
        return categoryRepository.findByName(name)
                                .map(category -> category.getDeletedAt() == null)
                                .orElse(false);
    }
}