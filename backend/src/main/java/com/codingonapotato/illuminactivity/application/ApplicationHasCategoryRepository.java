package com.codingonapotato.illuminactivity.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;
import com.codingonapotato.illuminactivity.category.Category;

public interface ApplicationHasCategoryRepository extends JpaRepository<ApplicationHasCategory, UUID> {
    /**
     * Find the application-category relationship between the given application and category
     * @param application the application
     * @param category the category
     * @return the matching application-category relationship, or an empty Optional if none exists
     */
    Optional<ApplicationHasCategory> findByApplicationAndCategory(Application application, Category category);

    /**
     * Find the active categories of an application. A category is active when neither the category nor its
     * relationship with the application is soft-deleted
     * @param applicationId id of the application
     * @return List of active categories of the application
     */
    @NativeQuery(value = """
        SELECT Category.*
        FROM ApplicationHasCategory as AC
        INNER JOIN Category ON AC.category_id = Category.id AND Category.deleted_at IS NULL
        WHERE AC.application_id = ?1 AND AC.deleted_at IS NULL
        """)
    List<Category> getActiveApplicationCategories(UUID applicationId);

    /**
     * Find all categories (active or soft-deleted) ever associated with an application
     * @param applicationId id of the application
     * @return List of all categories of the application
     */
    @NativeQuery(value = """
        SELECT Category.*
        FROM ApplicationHasCategory as AC
        INNER JOIN Category ON AC.category_id = Category.id
        WHERE AC.application_id = ?1
        """)
    List<Category> getAllApplicationCategories(UUID applicationId);
}
