package com.codingonapotato.illuminactivity.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.codingonapotato.illuminactivity.category.Category;

public interface ApplicationService {
    /**
     * Find and return a list of all tracked applications
     * @return List of tracked applications
     */
    List<Application> getTrackedApplications();

    /**
     * Return a list of all applications running on the host machine that belong to the user sorted in ascending order of application name
     * @return List of application sorted by application name belonging to the user
     */
    List<Application> getAllApplications();

    /**
     * Return the application that is running in the foreground
     * @return foregroundApplication
     */
    Application getForegroundApplication();

    /**
     * Return a list of active categories with an active application-category pair for the target application
     * @param target
     * @return List of active categories
     */
    List<Category> getActiveCategories(Application target);

    /**
     * Return a list of all categories for the target application regardless of whether the application-category pair is active
     * @param target
     * @return List of active categories
     */
    List<Category> getAllCategories(Application target);

    /**
     * Create a new relationship between the target application and category
     * @param target
     * @param category
     */
    void addCategory(Application target, Category category);

    /**
     * Remove the relationship between the target application and category
     * @param target
     * @param category
     */
    void removeCategory(Application target, Category category);

    /**
     * Update the 'tracked' state for the target application
     * @param target
     * @param tracked
     */
    void setApplicationTracked(Application target, Boolean tracked);

    /**
     * Find the application with the given id
     * @param id surrogate id of the application
     * @return the matching application, or an empty Optional if none exists
     */
    Optional<Application> findById(UUID id);
}