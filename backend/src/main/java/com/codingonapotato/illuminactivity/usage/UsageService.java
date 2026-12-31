package com.codingonapotato.illuminactivity.usage;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.codingonapotato.illuminactivity.application.Application;
import com.codingonapotato.illuminactivity.application.ApplicationHasCategory;
import com.codingonapotato.illuminactivity.category.Category;
import com.codingonapotato.illuminactivity.usage.exception.DuplicateUsageException;
import com.codingonapotato.illuminactivity.usage.exception.UsageDateTimeException;

public interface UsageService {
    /**
     * Find and return a list of all Usage records who's startTime is on the supplied date in the system's time zone
     * @param date
     * @return List of Usage records that start on the supplied date
     */
    List<Usage> getUsage(LocalDate date);

    /**
     * Find and return a list of all Usage records who's startTime is within the inclusive range [start, end]
     * @param start
     * @param end
     * @return List of Usage records that start within the specified time range
     */
    List<Usage> getUsage(Instant start, Instant end);

    /**
     * Create a new Usage record. Times are stored with microsecond precision
     * @param app
     * @param category
     * @param start
     * @param end
     * @return id of the new Usage record
     * @throws UsageDateTimeException if start is after end
     * @throws DuplicateUsageException if the application and category already have a Usage record with the start time
     */
    UUID addUsage(Application app, Category category, Instant start, Instant end);

    /**
     * Update the target Usage record. Times are stored with microsecond precision
     * @param usage
     * @param start
     * @param end
     * @param applicationCategory
     * @throws IllegalArgumentException if usage does not exist
     * @throws UsageDateTimeException if start is after end
     * @throws DuplicateUsageException if another Usage record has the same applicationCategory and start time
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