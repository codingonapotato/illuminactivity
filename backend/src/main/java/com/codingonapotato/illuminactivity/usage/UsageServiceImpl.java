package com.codingonapotato.illuminactivity.usage;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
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
    private UsageRepository usageRepository;
    private ApplicationHasCategoryRepository applicationCategoryRepository;

    public UsageServiceImpl(UsageRepository usageRepository, ApplicationHasCategoryRepository applicationCategoryRepository) {
        this.usageRepository = usageRepository;
        this.applicationCategoryRepository = applicationCategoryRepository;
    }

    @Override 
    public List<Usage> getUsage(LocalDate date) {
        Instant startTime = getInstant(LocalDateTime.of(date, LocalTime.MIN));
        Instant endTime = getInstant(LocalDateTime.of(date, LocalTime.MAX));
        return usageRepository.findAllByStartTimeBetween(startTime, endTime);
    }

    @Override
    public List<Usage> getUsage(LocalDateTime start, LocalDateTime end) {
        Instant startTime = getInstant(start);
        Instant endTime = getInstant(end);
        return usageRepository.findAllByStartTimeBetween(startTime, endTime);
    }

    @Override
    @Transactional
    public void addUsage(Application app, Category category, Instant start, Instant end) {
        ApplicationHasCategory applicationHasCategory = applicationCategoryRepository
            .findByApplicationAndCategory(app, category)
            .orElseThrow();
        Usage usage = new Usage(applicationHasCategory, start, end);
        
        Optional<Usage> optional = usageRepository.findByApplicationCategoryAndStartTime(applicationHasCategory, start);
        if (optional.isPresent())
            throw new DuplicateUsageException(usage);

        usageRepository.save(usage);
    }
    
    @Override
    @Transactional
    public void updateUsage(Usage usage, Instant start, Instant end, ApplicationHasCategory applicationCategory) {
        validateUsageExists(usage);
        usage.setTimeRange(start, end);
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

    private static Instant getInstant(LocalDateTime dateTime) {
        ZoneId zone = ZoneId.systemDefault();
        return dateTime.atZone(zone).toInstant();
    }
}