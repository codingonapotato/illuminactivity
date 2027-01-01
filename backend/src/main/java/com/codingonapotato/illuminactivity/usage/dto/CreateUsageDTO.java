package com.codingonapotato.illuminactivity.usage.dto;

import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

public record CreateUsageDTO(
    @NotNull @JsonProperty("application_id") UUID applicationId,
    @NotNull @JsonProperty("category_id") UUID categoryId,
    @NotNull String startTime,
    @NotNull String endTime
) { }
