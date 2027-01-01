package com.codingonapotato.illuminactivity.application;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.codingonapotato.illuminactivity.application.exception.DuplicateApplicationCategoryException;
import com.codingonapotato.illuminactivity.application.exception.DuplicateApplicationException;
import com.codingonapotato.illuminactivity.application.exception.InactiveApplicationCategoryException;
import com.codingonapotato.illuminactivity.category.Category;
import com.codingonapotato.illuminactivity.process.ProcessService;
import oshi.software.os.OSProcess;

@Service 
@Transactional (readOnly = true)
public class ApplicationServiceImpl implements ApplicationService {
    private final ApplicationRepository applicationRepository;
    private final ApplicationHasCategoryRepository applicationCategoryRepository;
    private final ProcessService processService;
    
    public ApplicationServiceImpl(ApplicationRepository applicationRepository, 
                                ApplicationHasCategoryRepository applicationCategoryRepository,
                                ProcessService processService) {
        this.applicationRepository = applicationRepository;
        this.applicationCategoryRepository = applicationCategoryRepository;
        this.processService = processService;
    }
    
    @Override 
    public List<Application> getTrackedApplications() {
        return applicationRepository.findByTrackedIsTrue();
    }
    
    @Override
    public List<Application> getAllApplications() {
        CompletableFuture<List<OSProcess>> processesFuture = CompletableFuture.supplyAsync(processService::getUserProcesses);
        CompletableFuture<Iterable<Application>> applicationsFuture = CompletableFuture.supplyAsync(applicationRepository::findAll);
        
        List<OSProcess> processes = processesFuture.join();
        Iterable<Application> persistedApps = applicationsFuture.join();

        List<Application> applications = new ArrayList<>();
        Set<String> paths = new HashSet<>();
        persistedApps.forEach(app -> {
            paths.add(app.getPath());
            applications.add(app);
        });
        processes.forEach(process -> {
            if (paths.contains(process.getPath()))
                return;
            paths.add(process.getPath());
            boolean tracked = false; 
            applications.add(new Application(process.getPath(), process.getName(), tracked));
        });

        applications.sort(Comparator.comparing(Application::getProductName, String.CASE_INSENSITIVE_ORDER));

        return applications;
    }

    @Override
    public Optional<Application> getForegroundApplication() {
        CompletableFuture<Optional<OSProcess>> processFuture = CompletableFuture.supplyAsync(processService::getForegroundProcess);
        CompletableFuture<List<Application>> applicationsFuture = CompletableFuture.supplyAsync(this::getAllApplications);

        Optional<OSProcess> foregroundProcess = processFuture.join();
        List<Application> applications = applicationsFuture.join();
        if (foregroundProcess.isEmpty())
            return Optional.empty();

        OSProcess process = foregroundProcess.get();
        String processPath = process.getPath();

        Application foregroundApplication;
        try {
            foregroundApplication = applications.stream().filter(a -> a.getPath().equals(processPath))
                                                        .toList()
                                                        .getFirst();
        } catch (NoSuchElementException e) {
            foregroundApplication = new Application(process.getPath(), process.getName(), false);
        }
        
        return Optional.of(foregroundApplication);
    }   

    @Override
    @Transactional
    public UUID createApplication(String path, String productName, Boolean tracked) {
        if (applicationRepository.existsByPath(path))
            throw new DuplicateApplicationException(path);

        return applicationRepository.save(new Application(path, productName, tracked)).getId();
    }

    @Override
    public List<Category> getActiveCategories(Application target) {
        return applicationCategoryRepository.getActiveApplicationCategories(target.getId());
    }

    @Override
    public List<Category> getAllCategories(Application target) {
        return applicationCategoryRepository.getAllApplicationCategories(target.getId());
    }

    @Override
    @Transactional 
    public void addCategory(Application target, Category category) {
        ApplicationHasCategory.validateCategory(category);
        ApplicationHasCategory applicationCategory;
        Optional<ApplicationHasCategory> optional =
            applicationCategoryRepository.findByApplicationAndCategory(target, category);
        if (optional.isPresent()) {
            applicationCategory = optional.get();
            if (applicationCategory.getDeletedAt() == null) {
                throw new DuplicateApplicationCategoryException(applicationCategory);
            }
            applicationCategory.setDeletedAt(null);
        } else {
            applicationCategory = new ApplicationHasCategory(target, category);
        }

        applicationCategoryRepository.save(applicationCategory);
    }

    @Override
    @Transactional
    public void removeCategory(Application target, Category category) {
        ApplicationHasCategory applicationCategory = applicationCategoryRepository
            .findByApplicationAndCategory(target, category)
            .orElseThrow(() -> new InactiveApplicationCategoryException(new ApplicationHasCategory(target, category)));
        
        if (applicationCategory.getDeletedAt() != null)
            throw new InactiveApplicationCategoryException(applicationCategory);
        
        applicationCategory.setDeletedAt(Instant.now());
        applicationCategoryRepository.save(applicationCategory);
    }

    @Override
    @Transactional
    public void updateCategories(Application target, List<Category> toAdd, List<Category> toRemove) {
        toAdd.forEach(category -> addCategory(target, category));
        toRemove.forEach(category -> removeCategory(target, category));
    }

    @Override
    @Transactional
    public void setApplicationTracked(Application target, Boolean tracked) {
        target.setTracked(tracked);
        applicationRepository.save(target);
    }

    @Override
    @Transactional
    public void setApplicationsTracked(Map<Application, Boolean> trackedStates) {
        trackedStates.forEach(this::setApplicationTracked);
    }

    @Override
    public Optional<Application> findById(UUID id) {
        return applicationRepository.findById(id);
    }
}
