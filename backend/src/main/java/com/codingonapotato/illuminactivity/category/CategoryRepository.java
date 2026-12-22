package com.codingonapotato.illuminactivity.category;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, UUID> {
    /**
     * Find the category (active or soft-deleted) with the given name
     * @param name name of the category
     * @return the matching category, or an empty Optional if none exists
     */
    Optional<Category> findByName(String name);

    /**
     * Determine whether a category (active or soft-deleted) with the given name exists
     * @param name name of the category
     * @return true if a category with the given name exists. Otherwise, false
     */
    boolean existsByName(String name);
}
