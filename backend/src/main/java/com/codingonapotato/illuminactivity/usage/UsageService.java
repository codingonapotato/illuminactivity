package com.codingonapotato.illuminactivity.usage;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.codingonapotato.illuminactivity.application.Application;
import com.codingonapotato.illuminactivity.application.ApplicationHasCategory;
import com.codingonapotato.illuminactivity.category.Category;

public interface UsageService {
    /**
     * Find and return a list of all Usage records who's startTime is on the supplied date
     * @param date
     * @return List of Usage records that start on the supplied date
     */
    List<Usage> getUsage(LocalDate date);

    /**
     * Find and return a list of all Usage records who's startTime is between the specified time range
     * @param start
     * @param end
     * @return List of Usage records that start within the specified time range
     */
    List<Usage> getUsage(LocalDateTime start, LocalDateTime end);

    /**
     * Create a new Usage record
     * @param app
     * @param category
     * @param start
     * @param end
     */
    void addUsage(Application app, Category category, Instant start, Instant end);

    /**
     * Update the target Usage record
     * @param usage
     * @param start
     * @param end
     * @param applicationCategory
     * @throws IllegalArgumentException if usage does not exist
     */
    void updateUsage(Usage usage, Instant start, Instant end, ApplicationHasCategory applicationCategory);

    /**
     * Delete the target Usage record
     * @param usage
     * @throws IllegalArgumentException if usage does not exist
     */
    void deleteUsage(Usage usage);

    /**
     * Find the Usage record with the given id
     * @param id surrogate id of the Usage record
     * @return the matching Usage record, or an empty Optional if none exists
     */
    Optional<Usage> findById(UUID id);
}