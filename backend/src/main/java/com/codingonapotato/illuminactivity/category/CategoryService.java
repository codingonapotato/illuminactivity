package com.codingonapotato.illuminactivity.category;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.codingonapotato.illuminactivity.category.exception.DuplicateCategoryException;

public interface CategoryService {
    /**
     * Finds and returns a list of all active categories
     * @return List of active categories
     */
    List<Category> getCategories();

    /**
     * Determine whether a category (active or soft-deleted) with the given name exists
     * @param name
     * @return true if a category with the given name exists. Otherwise, false
     */
    boolean categoryNameExists(String name);

    /**
     * Create a category. If a soft-deleted category already has the name, that category is reactivated with the colour
     * @param name
     * @param colour
     * @return id of the created or reactivated category
     * @throws DuplicateCategoryException if an active category already has the name
     */
    UUID createCategory(String name, String colour);

    /**
     * Update a category. If a soft-deleted category already has newName, that category is reactivated with newColour
     * and target is soft-deleted
     * @param target
     * @param newName
     * @param newColour
     * @throws DuplicateCategoryException if another active category already has newName
     */
    void editCategory(Category target, String newName, String newColour);

    /**
     * Soft-delete a category. Does nothing if the category is already soft-deleted
     * @param target
     */
    void deleteCategory(Category target);

    /**
     * Find the category (active or soft-deleted) with the given id
     * @param id surrogate id of the category
     * @return the matching category, or an empty Optional if none exists
     */
    Optional<Category> findById(UUID id);
}