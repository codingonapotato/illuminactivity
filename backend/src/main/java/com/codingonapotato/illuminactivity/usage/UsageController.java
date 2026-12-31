package com.codingonapotato.illuminactivity.usage;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.codingonapotato.illuminactivity.application.Application;
import com.codingonapotato.illuminactivity.application.ApplicationService;
import com.codingonapotato.illuminactivity.category.Category;
import com.codingonapotato.illuminactivity.rest.RequestParser;
import com.codingonapotato.illuminactivity.rest.dto.CreatedDTO;
import com.codingonapotato.illuminactivity.rest.exception.InvalidRequestException;
import com.codingonapotato.illuminactivity.rest.exception.ResourceNotFoundException;
import com.codingonapotato.illuminactivity.usage.dto.CreateUsageDTO;
import com.codingonapotato.illuminactivity.usage.dto.UpdateUsageDTO;
import com.codingonapotato.illuminactivity.usage.dto.UsageDTO;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/usages")
public class UsageController {
    private static final String START_TIME_FIELD = "startTime";
    private static final String END_TIME_FIELD = "endTime";

    private final UsageService usageService;
    private final ApplicationService applicationService;

    public UsageController(UsageService usageService, ApplicationService applicationService) {
        this.usageService = usageService;
        this.applicationService = applicationService;
    }

    /**
     * Return the usages that start on the user's local day that contains an instant (?on) or within an inclusive time
     * range (?after and ?before). The backend runs on the user's computer, so its time zone is the user's
     * @param query all query parameters. A map holds the first value of a repeated one, whereas a String would hold every
     * value joined by commas
     */
    @GetMapping
    public List<UsageDTO> getUsages(@RequestParam Map<String, String> query) {
        Instant on = parseParameter(query, "on");
        Instant after = parseParameter(query, "after");
        Instant before = parseParameter(query, "before");
        return findUsages(on, after, before).stream().map(UsageDTO::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedDTO createUsage(@Valid @RequestBody CreateUsageDTO request) {
        Instant startTime = RequestParser.parseInstant(START_TIME_FIELD, request.startTime());
        Instant endTime = RequestParser.parseInstant(END_TIME_FIELD, request.endTime());
        Application application = applicationService.findById(request.applicationId())
            .orElseThrow(() -> new InvalidRequestException(
                String.format("Application with id '%s' does not exist", request.applicationId())));
        Category category = applicationService.getAllCategories(application).stream()
            .filter(candidate -> candidate.getId().equals(request.categoryId()))
            .findFirst()
            .orElseThrow(() -> new InvalidRequestException(
                String.format("The application does not have a category with id '%s'", request.categoryId())));

        return new CreatedDTO(usageService.addUsage(application, category, startTime, endTime).toString());
    }

    @PatchMapping("/{id}")
    public void updateUsage(@PathVariable UUID id, @RequestBody UpdateUsageDTO update) {
        Usage usage = findUsage(id);
        Instant startTime = update.startTime() == null
            ? usage.getStartTime() : RequestParser.parseInstant(START_TIME_FIELD, update.startTime());
        Instant endTime = update.endTime() == null
            ? usage.getEndTime() : RequestParser.parseInstant(END_TIME_FIELD, update.endTime());
        usageService.updateUsage(usage, startTime, endTime, usage.getApplicationCategory());
    }

    @DeleteMapping("/{id}")
    public void deleteUsage(@PathVariable UUID id) {
        usageService.deleteUsage(findUsage(id));
    }

    private Usage findUsage(UUID id) {
        return usageService.findById(id).orElseThrow(() -> new ResourceNotFoundException("Usage"));
    }

    /**
     * @return the parsed query parameter, or null if it was not supplied
     */
    private static Instant parseParameter(Map<String, String> query, String name) {
        String value = query.get(name);
        return value == null ? null : RequestParser.parseInstant(name, value);
    }

    private List<Usage> findUsages(Instant on, Instant after, Instant before) {
        if (on != null && after == null && before == null)
            return usageService.getUsage(LocalDate.ofInstant(on, ZoneId.systemDefault()));
        if (on == null && after != null && before != null)
            return usageService.getUsage(after, before);
        throw new InvalidRequestException("Query parameters must be either 'on' alone or 'after' and 'before' together");
    }
}
