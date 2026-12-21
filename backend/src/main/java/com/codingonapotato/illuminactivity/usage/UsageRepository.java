package com.codingonapotato.illuminactivity.usage;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.codingonapotato.illuminactivity.application.ApplicationHasCategory;

public interface UsageRepository extends JpaRepository<Usage, UUID> {
    /**
     * Find all Usage records whose startTime is within the inclusive range [start, end]
     * @param start inclusive lower bound of the start time
     * @param end inclusive upper bound of the start time
     * @return List of Usage records that start within the specified range
     */
    List<Usage> findAllByStartTimeBetween(Instant start, Instant end);

    /**
     * Find the Usage record identified by its natural key
     * @param applicationCategory application-category relationship the usage belongs to
     * @param startTime start time of the usage
     * @return the matching Usage record, or an empty Optional if none exists
     */
    Optional<Usage> findByApplicationCategoryAndStartTime(ApplicationHasCategory applicationCategory, Instant startTime);
}
