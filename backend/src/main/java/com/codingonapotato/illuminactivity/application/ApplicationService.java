package com.codingonapotato.illuminactivity.application;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import com.codingonapotato.illuminactivity.application.exception.DuplicateApplicationCategoryException;
import com.codingonapotato.illuminactivity.application.exception.DuplicateApplicationException;
import com.codingonapotato.illuminactivity.application.exception.InactiveApplicationCategoryException;
import com.codingonapotato.illuminactivity.category.Category;
import com.codingonapotato.illuminactivity.category.exception.InactiveCategoryException;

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
     * @return the foreground application, or an empty Optional if no window is in the foreground
     */
    Optional<Application> getForegroundApplication();

    /**
     * Persist an application
     * @param path
     * @param productName
     * @param tracked
     * @return id of the new application
     * @throws DuplicateApplicationException if an application with the path is already persisted
     */
    UUID createApplication(String path, String productName, Boolean tracked);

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
     * @throws InactiveApplicationCategoryException if the target application does not have the category
     */
    void removeCategory(Application target, Category category);

    /**
     * Add categories to and remove categories from the target application. Either all changes are applied or none are
     * @param target
     * @param toAdd
     * @param toRemove
     * @throws InactiveCategoryException if an added category is soft-deleted
     * @throws DuplicateApplicationCategoryException if the target application already has an added category
     * @throws InactiveApplicationCategoryException if the target application does not have a removed category
     */
    void updateCategories(Application target, List<Category> toAdd, List<Category> toRemove);

    /**
     * Update the 'tracked' state for the target application
     * @param target
     * @param tracked
     */
    void setApplicationTracked(Application target, Boolean tracked);

    /**
     * Update the 'tracked' state of multiple applications. Either all updates are applied or none are
     * @param trackedStates new 'tracked' state of each application
     */
    void setApplicationsTracked(Map<Application, Boolean> trackedStates);

    /**
     * Find the application with the given id
     * @param id surrogate id of the application
     * @return the matching application, or an empty Optional if none exists
     */
    Optional<Application> findById(UUID id);
}