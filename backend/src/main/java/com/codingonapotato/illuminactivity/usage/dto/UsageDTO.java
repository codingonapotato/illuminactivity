package com.codingonapotato.illuminactivity.usage.dto;

import com.codingonapotato.illuminactivity.application.ApplicationHasCategory;
import com.codingonapotato.illuminactivity.usage.Usage;

public record UsageDTO(String id, String applicationId, String categoryId, String startTime, String endTime) {
    public static UsageDTO from(Usage usage) {
        ApplicationHasCategory applicationCategory = usage.getApplicationCategory();
        return new UsageDTO(
            usage.getId().toString(),
            applicationCategory.getApplication().getId().toString(),
            applicationCategory.getCategory().getId().toString(),
            usage.getStartTime().toString(),
            usage.getEndTime().toString()
        );
    }
}
