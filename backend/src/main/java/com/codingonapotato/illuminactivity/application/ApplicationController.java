package com.codingonapotato.illuminactivity.application;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.codingonapotato.illuminactivity.application.dto.ApplicationDTO;
import com.codingonapotato.illuminactivity.application.dto.CategoryAction;
import com.codingonapotato.illuminactivity.application.dto.CreateApplicationDTO;
import com.codingonapotato.illuminactivity.application.dto.UpdateApplicationCategoryDTO;
import com.codingonapotato.illuminactivity.application.dto.UpdateApplicationDTO;
import com.codingonapotato.illuminactivity.category.Category;
import com.codingonapotato.illuminactivity.category.CategoryService;
import com.codingonapotato.illuminactivity.category.dto.CategoryDTO;
import com.codingonapotato.illuminactivity.rest.dto.CreatedDTO;
import com.codingonapotato.illuminactivity.rest.exception.InvalidRequestException;
import com.codingonapotato.illuminactivity.rest.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/applications")
public class ApplicationController {
    private static final String RESOURCE_NAME = "Application";
    private final ApplicationService applicationService;
    private final CategoryService categoryService;

    public ApplicationController(ApplicationService applicationService, CategoryService categoryService) {
        this.applicationService = applicationService;
        this.categoryService = categoryService;
    }

    /**
     * Return a list of all applications, or a list of only the foreground application if ?foreground=true. That list is
     * empty if no window is in the foreground
     */
    @GetMapping
    public List<ApplicationDTO> getApplications(@RequestParam(defaultValue = "false") boolean foreground) {
        List<Application> applications = foreground
            ? applicationService.getForegroundApplication().stream().toList()
            : applicationService.getAllApplications();
        return applications.stream().map(ApplicationDTO::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedDTO createApplication(@Valid @RequestBody CreateApplicationDTO request) {
        UUID id = applicationService.createApplication(request.path(), request.productName(), request.tracked());
        return new CreatedDTO(id.toString());
    }

    @PatchMapping
    public void updateApplications(@RequestBody List<@NotNull @Valid UpdateApplicationDTO> updates) {
        Map<Application, Boolean> trackedStates = new HashMap<>();
        updates.forEach(update -> {
            Application application = applicationService.findById(update.id())
                .orElseThrow(() -> new InvalidRequestException(
                    String.format("Application with id '%s' does not exist", update.id())));
            trackedStates.put(application, update.tracked());
        });
        applicationService.setApplicationsTracked(trackedStates);
    }

    @GetMapping("/{id}/categories")
    public List<CategoryDTO> getCategories(@PathVariable UUID id) {
        return applicationService.getActiveCategories(findApplication(id)).stream().map(CategoryDTO::from).toList();
    }

    @PatchMapping("/{id}/categories")
    public void updateCategories(@PathVariable UUID id,
                                @RequestBody List<@NotNull @Valid UpdateApplicationCategoryDTO> updates) {
        Application application = findApplication(id);
        requireUniqueCategories(updates);
        applicationService.updateCategories(application,
            findCategories(updates, CategoryAction.ADD), findCategories(updates, CategoryAction.REMOVE));
    }

    private Application findApplication(UUID id) {
        return applicationService.findById(id).orElseThrow(() -> new ResourceNotFoundException(RESOURCE_NAME));
    }

    private List<Category> findCategories(List<UpdateApplicationCategoryDTO> updates, CategoryAction action) {
        return updates.stream()
            .filter(update -> update.action() == action)
            .map(update -> findActiveCategory(update.categoryId()))
            .toList();
    }

    /**
     * Soft-deleted categories are reported as missing because clients are not aware of soft deletion
     */
    private Category findActiveCategory(UUID id) {
        return categoryService.findById(id)
            .filter(category -> category.getDeletedAt() == null)
            .orElseThrow(() -> new InvalidRequestException(String.format("Category with id '%s' does not exist", id)));
    }

    private static void requireUniqueCategories(List<UpdateApplicationCategoryDTO> updates) {
        Set<UUID> categoryIds = new HashSet<>();
        updates.forEach(update -> {
            if (!categoryIds.add(update.categoryId()))
                throw new InvalidRequestException(
                    String.format("Category with id '%s' is listed more than once", update.categoryId()));
        });
    }
}
