package com.codingonapotato.illuminactivity.category.dto;

import jakarta.validation.constraints.NotNull;

/**
 * The format of the name and colour is validated by Category
 */
public record CreateCategoryDTO(@NotNull String name, @NotNull String colour) { }
