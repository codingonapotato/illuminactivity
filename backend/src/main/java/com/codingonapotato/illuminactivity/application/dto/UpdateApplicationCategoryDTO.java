package com.codingonapotato.illuminactivity.application.dto;

import java.util.UUID;
import jakarta.validation.constraints.NotNull;

public record UpdateApplicationCategoryDTO(@NotNull UUID categoryId, @NotNull CategoryAction action) { }
