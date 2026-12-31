package com.codingonapotato.illuminactivity.usage;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.codingonapotato.illuminactivity.application.Application;
import com.codingonapotato.illuminactivity.application.ApplicationHasCategory;
import com.codingonapotato.illuminactivity.application.ApplicationHasCategoryRepository;
import com.codingonapotato.illuminactivity.category.Category;
import com.codingonapotato.illuminactivity.usage.exception.DuplicateUsageException;

@Service 
@Transactional(readOnly = true)
public class UsageServiceImpl implements UsageService {
    private static final ChronoUnit STORED_PRECISION = ChronoUnit.MICROS;
    private UsageRepository usageRepository;
    private ApplicationHasCategoryRepository applicationCategoryRepository;

    public UsageServiceImpl(UsageRepository usageRepository, ApplicationHasCategoryRepository applicationCategoryRepository) {
        this.usageRepository = usageRepository;
        this.applicationCategoryRepository = applicationCategoryRepository;
    }

    @Override 
    public List<Usage> getUsage(LocalDate date) {
        ZoneId zone = ZoneId.systemDefault();
        Instant startTime = date.atStartOfDay(zone).toInstant();
        Instant nextMidnight = date.plusDays(1).atStartOfDay(zone).toInstant();
        return getUsage(startTime, nextMidnight.minus(1, STORED_PRECISION));
    }

    @Override
    public List<Usage> getUsage(Instant start, Instant end) {
        return usageRepository.findAllByStartTimeBetween(start, end);
    }

    @Override
    @Transactional
    public UUID addUsage(Application app, Category category, Instant start, Instant end) {
        ApplicationHasCategory applicationHasCategory = applicationCategoryRepository
            .findByApplicationAndCategory(app, category)
            .orElseThrow();
        Usage usage = new Usage(applicationHasCategory, start.truncatedTo(STORED_PRECISION), end.truncatedTo(STORED_PRECISION));
        
        Optional<Usage> optional = usageRepository
            .findByApplicationCategoryAndStartTime(applicationHasCategory, usage.getStartTime());
        if (optional.isPresent())
            throw new DuplicateUsageException(usage);

        return usageRepository.save(usage).getId();
    }
    
    @Override
    @Transactional
    public void updateUsage(Usage usage, Instant start, Instant end, ApplicationHasCategory applicationCategory) {
        validateUsageExists(usage);
        Usage updated = new Usage(applicationCategory, start.truncatedTo(STORED_PRECISION), end.truncatedTo(STORED_PRECISION));
        boolean isDuplicate = usageRepository
            .findByApplicationCategoryAndStartTime(applicationCategory, updated.getStartTime())
            .filter(existing -> !existing.getId().equals(usage.getId()))
            .isPresent();
        if (isDuplicate)
            throw new DuplicateUsageException(updated);

        usage.setTimeRange(updated.getStartTime(), updated.getEndTime());
        usage.setApplicationCategory(applicationCategory);
        usageRepository.save(usage);
    }

    @Override 
    @Transactional
    public void deleteUsage(Usage usage) {
        validateUsageExists(usage);
        usageRepository.delete(usage);
    }

    @Override
    public Optional<Usage> findById(UUID id) {
        return usageRepository.findById(id);
    }

    /**
     * Reject a Usage that has no matching record, either because it was never persisted (no surrogate id) or because
     * its record has since been deleted. Repository delete/save calls would otherwise silently do nothing, insert a new
     * record, or fail with an unrelated persistence exception
     * @param usage
     * @throws IllegalArgumentException if usage has no id or no record exists with its id
     */
    private void validateUsageExists(Usage usage) {
        if (usage.getId() == null || !usageRepository.existsById(usage.getId()))
            throw new IllegalArgumentException("Usage does not exist");
    }
}