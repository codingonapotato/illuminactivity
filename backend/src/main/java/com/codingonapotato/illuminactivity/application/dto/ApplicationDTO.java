package com.codingonapotato.illuminactivity.application.dto;

import java.util.Objects;
import com.codingonapotato.illuminactivity.application.Application;

/**
 * @param id id of the application, or an empty string if it is running but has not been persisted yet
 * @param path
 * @param name
 * @param tracked
 */
public record ApplicationDTO(String id, String path, String name, Boolean tracked) {
    private static final String UNPERSISTED_ID = "";

    public static ApplicationDTO from(Application application) {
        return new ApplicationDTO(
            Objects.toString(application.getId(), UNPERSISTED_ID),
            application.getPath(),
            application.getProductName(),
            application.getTracked()
        );
    }
}
