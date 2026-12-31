package com.codingonapotato.illuminactivity.application.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateApplicationDTO(
    @NotBlank String path,
    @NotBlank @JsonProperty("product_name") String productName,
    @NotNull Boolean tracked
) { }
