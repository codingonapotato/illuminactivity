package com.codingonapotato.illuminactivity.application.dto;

import java.util.UUID;
import jakarta.validation.constraints.NotNull;

public record UpdateApplicationDTO(@NotNull UUID id, @NotNull Boolean tracked) { }
